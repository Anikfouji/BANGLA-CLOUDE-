const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";
const FREE_QUOTA = 5368709120;

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid) {
  return {
    userId: uid,
    displayName: "Anik Das",
    email: "anik@example.com",
    planTier: "free",
    quotaBytes: FREE_QUOTA,
    preferredLanguage: "bn",
    appearanceMode: "light",
    createdAt: new Date(),
    updatedAt: new Date(),
  };
}

function validFile(uid) {
  return {
    userId: uid,
    name: "passport_scan.pdf",
    mimeType: "application/pdf",
    category: "document",
    sizeBytes: 245760,
    folderPath: "/",
    isFavorite: false,
    isTrashed: false,
    createdAt: new Date(),
    updatedAt: new Date(),
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write profiles or files", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("files").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID))
  );
});

test("Authenticated owner can create and update their own profile preferences", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);
  await assertSucceeds(profileRef.set(validProfile(ALICE_UID)));
  await assertSucceeds(
    profileRef.update({
      preferredLanguage: "en",
      appearanceMode: "dark",
      updatedAt: new Date(),
    })
  );
});

test("Owner cannot self-escalate planTier or quotaBytes (Shadow Update / Privilege Guard)", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);
  await assertSucceeds(profileRef.set(validProfile(ALICE_UID)));

  await assertFails(
    profileRef.update({
      planTier: "premium",
      updatedAt: new Date(),
    })
  );

  await assertFails(
    profileRef.update({
      quotaBytes: 99999999999,
      updatedAt: new Date(),
    })
  );

  await assertFails(
    profileRef.update({
      isAdmin: true,
      updatedAt: new Date(),
    })
  );
});

test("Cross-user access to profile, files, and activity is denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set(validProfile(BOB_UID));
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("files")
      .doc("bob_file_1")
      .set(validFile(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("files").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("files")
      .doc("bob_file_1")
      .delete()
  );
});

test("Owner can create, list, favorite, rename, and delete own files", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const fileRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("files")
    .doc("file_01");

  await assertSucceeds(fileRef.set(validFile(ALICE_UID)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("files").get()
  );
  await assertSucceeds(
    fileRef.update({
      isFavorite: true,
      name: "renamed_passport.pdf",
      updatedAt: new Date(),
    })
  );
  await assertSucceeds(fileRef.delete());
});

test("Activity events are append-only (create succeeds, update/delete fail)", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const actRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("activity")
    .doc("evt_1");

  await assertSucceeds(
    actRef.set({
      userId: ALICE_UID,
      eventType: "upload",
      title: "Uploaded passport_scan.pdf",
      detail: "240 KB",
      createdAt: new Date(),
    })
  );
  await assertFails(actRef.update({ title: "Tampered" }));
  await assertFails(actRef.delete());
});

test("APK, archive, sha256, and isHidden file operations succeed for owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const apkRef = aliceDb.collection("users").doc(ALICE_UID).collection("files").doc("apk_1");
  await assertSucceeds(
    apkRef.set({
      ...validFile(ALICE_UID),
      name: "app-release.apk",
      mimeType: "application/vnd.android.package-archive",
      category: "apk",
      sha256: "abc123def456",
      isHidden: false,
    })
  );
  await assertSucceeds(apkRef.update({ isHidden: true, updatedAt: new Date() }));
});

test("Owner shares & shared_links enforce exact-get without listing and strict owner writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  const sharePayload = {
    shareId: "share_001",
    token: "tok_001_abcdefgh",
    userId: ALICE_UID,
    fileId: "file_01",
    fileName: "passport_scan.pdf",
    mimeType: "application/pdf",
    sizeBytes: 245760,
    category: "document",
    allowDownload: true,
    hasPassword: false,
    expiresAtMs: 0,
    isRevoked: false,
    createdAtMs: Date.now(),
  };

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("shares").doc("share_001").set(sharePayload)
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("shares").doc("share_001").get()
  );

  // shared_links exact create/get vs list & cross-user tamper
  const tokenRefAlice = aliceDb.collection("shared_links").doc("tok_001_abcdefgh");
  const tokenRefBob = bobDb.collection("shared_links").doc("tok_001_abcdefgh");
  await assertSucceeds(tokenRefAlice.set(sharePayload));
  await assertSucceeds(tokenRefBob.get());
  await assertFails(unauthDb.collection("shared_links").doc("tok_001_abcdefgh").get());
  await assertFails(aliceDb.collection("shared_links").get());
  await assertFails(bobDb.collection("shared_links").get());
  await assertFails(tokenRefBob.update({ isRevoked: true }));
  await assertFails(tokenRefBob.delete());
  await assertSucceeds(tokenRefAlice.update({ expiresAtMs: Date.now() - 60000 }));
  await assertFails(tokenRefBob.get());
  await assertSucceeds(tokenRefAlice.get());
  await assertSucceeds(tokenRefAlice.update({ expiresAtMs: 0 }));
  await assertSucceeds(tokenRefBob.get());
  await assertSucceeds(tokenRefAlice.update({ isRevoked: true }));
  await assertFails(tokenRefBob.get());
  await assertSucceeds(tokenRefAlice.get());
});

test("Device sessions are strictly scoped to account owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const sessRef = aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("dev_1");

  await assertSucceeds(
    sessRef.set({
      id: "dev_1",
      deviceName: "Pixel 9",
      mode: "Google Sync",
      lastSeenMs: Date.now(),
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("sessions").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("sessions").get());
});

