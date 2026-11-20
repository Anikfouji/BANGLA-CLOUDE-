package com.example.data.firebase

import com.example.base.FirestoreEmulatorTestBase
import com.google.firebase.firestore.FirebaseFirestoreException
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class CloudStorageRepositoryRuleTest : FirestoreEmulatorTestBase() {

  @Test
  fun ensureUserProfile_authenticatedOwner_createsProfileAndObservesIt() = runBlocking {
    val uid = signInTestUser("alice_${UUID.randomUUID()}@test.com")
    val repo = CloudStorageRepository(firestore)

    withTimeout(DEFAULT_TIMEOUT_MS) {
      repo.ensureUserProfile(
        userId = uid,
        displayName = "Alice Rahman",
        email = "alice@test.com",
        photoUrl = null,
        preferredLanguage = "bn",
        appearanceMode = "light"
      )
    }

    val profile =
      withTimeout(FLOW_TIMEOUT_MS) {
        repo.observeUserProfile(uid).first { it != null }
      }
    assertNotNull(profile)
    assertEquals("free", profile!!.planTier)
    assertEquals("bn", profile.preferredLanguage)
  }

  @Test
  fun registerFile_and_observeFiles_succeedsForOwner() = runBlocking {
    val uid = signInTestUser("owner_${UUID.randomUUID()}@test.com")
    val repo = CloudStorageRepository(firestore)

    val fileId =
      withTimeout(DEFAULT_TIMEOUT_MS) {
        repo.registerFile(
          userId = uid,
          name = "dhaka_sunset.jpg",
          mimeType = "image/jpeg",
          sizeBytes = 102400L
        )
      }
    assertTrue(fileId.isNotBlank())

    val files =
      withTimeout(FLOW_TIMEOUT_MS) {
        repo.observeFiles(uid).first { list -> list.any { it.id == fileId } }
      }
    assertTrue(files.any { it.id == fileId && it.name == "dhaka_sunset.jpg" })
  }

  @Test
  fun observeFiles_crossUserAccess_failsWithPermissionDenied() = runBlocking {
    val aliceUid = signInTestUser("alice_iso_${UUID.randomUUID()}@test.com")
    val aliceRepo = CloudStorageRepository(firestore)
    withTimeout(DEFAULT_TIMEOUT_MS) {
      aliceRepo.registerFile(
        userId = aliceUid,
        name = "private_doc.pdf",
        mimeType = "application/pdf",
        sizeBytes = 4096L
      )
    }

    signInTestUser("bob_iso_${UUID.randomUUID()}@test.com")
    val bobRepo = CloudStorageRepository(firestore)

    try {
      withTimeout(FLOW_TIMEOUT_MS) { bobRepo.observeFiles(aliceUid).first() }
      fail("Expected PERMISSION_DENIED when Bob observes Alice's files")
    } catch (e: Exception) {
      val firestoreEx = e.unwrapFirestoreException()
      assertNotNull("Expected nested FirebaseFirestoreException, got $e", firestoreEx)
      assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, firestoreEx!!.code)
    }
  }

  @Test
  fun observeFiles_unauthenticatedCaller_failsWithPermissionDenied() = runBlocking {
    auth.signOut()
    val repo = CloudStorageRepository(firestore)

    try {
      withTimeout(FLOW_TIMEOUT_MS) { repo.observeFiles("some_uid_123").first() }
      fail("Expected PERMISSION_DENIED when unauthenticated")
    } catch (e: Exception) {
      val firestoreEx = e.unwrapFirestoreException()
      assertNotNull("Expected nested FirebaseFirestoreException, got $e", firestoreEx)
      assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, firestoreEx!!.code)
    }
  }

  private companion object {
    const val DEFAULT_TIMEOUT_MS = 5000L
    const val FLOW_TIMEOUT_MS = 4000L
  }
}
