package com.example.share

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.util.Log
import com.example.data.local.LocalFileVaultEngine
import com.example.data.model.NearbyPeer
import com.example.data.model.TransferDirection
import com.example.data.model.TransferJob
import com.example.data.model.TransferStatus
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.InputStreamReader
import java.io.RandomAccessFile
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.json.JSONArray
import org.json.JSONObject

class FastShareManager(
  private val context: Context,
  private val vaultEngine: LocalFileVaultEngine,
  private val onFileReceived: (name: String, mimeType: String, sizeBytes: Long, path: String) -> Unit
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val nsdManager = context.applicationContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
  private val historyFile = File(context.applicationContext.filesDir, "fastshare_history.json")
  private val sendSemaphore = Semaphore(permits = 2)

  private val _transfers = MutableStateFlow<List<TransferJob>>(loadHistory())
  val transfers: StateFlow<List<TransferJob>> = _transfers.asStateFlow()

  private val _nearbyPeers = MutableStateFlow<List<NearbyPeer>>(emptyList())
  val nearbyPeers: StateFlow<List<NearbyPeer>> = _nearbyPeers.asStateFlow()

  private val _isScanning = MutableStateFlow(false)
  val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

  private val _receiverPairingUri = MutableStateFlow<String?>(null)
  val receiverPairingUri: StateFlow<String?> = _receiverPairingUri.asStateFlow()

  private val _receiverPort = MutableStateFlow<Int?>(null)
  val receiverPort: StateFlow<Int?> = _receiverPort.asStateFlow()

  private val _localHostIp = MutableStateFlow(findLocalIpv4Address())
  val localHostIp: StateFlow<String> = _localHostIp.asStateFlow()

  private var serverSocket: ServerSocket? = null
  private var acceptJob: Job? = null
  private var registrationListener: NsdManager.RegistrationListener? = null
  private var discoveryListener: NsdManager.DiscoveryListener? = null
  private var pairingToken: String = UUID.randomUUID().toString().take(8)

  private val pausedJobIds = ConcurrentHashMap.newKeySet<String>()
  private val cancelledJobIds = ConcurrentHashMap.newKeySet<String>()

  fun startDiscovery() {
    if (_isScanning.value) return
    val manager = nsdManager ?: return
    _isScanning.value = true
    _nearbyPeers.value = emptyList()
    val listener =
      object : NsdManager.DiscoveryListener {
        override fun onDiscoveryStarted(regType: String) {}
        override fun onServiceFound(service: NsdServiceInfo) {
          if (service.serviceType.contains("_lifemate")) {
            @Suppress("DEPRECATION")
            manager.resolveService(
              service,
              object : NsdManager.ResolveListener {
                override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
                override fun onServiceResolved(resolved: NsdServiceInfo) {
                  val host = resolved.host?.hostAddress ?: return
                  val port = resolved.port
                  if (port == _receiverPort.value && host == _localHostIp.value) return
                  val peer =
                    NearbyPeer(
                      serviceName = resolved.serviceName,
                      deviceName = resolved.serviceName.removePrefix("LIFEMATE-"),
                      host = host,
                      port = port
                    )
                  _nearbyPeers.value =
                    (_nearbyPeers.value.filterNot { it.host == host && it.port == port } + peer)
                }
              }
            )
          }
        }
        override fun onServiceLost(service: NsdServiceInfo) {
          _nearbyPeers.value = _nearbyPeers.value.filterNot { it.serviceName == service.serviceName }
        }
        override fun onDiscoveryStopped(serviceType: String) {
          _isScanning.value = false
        }
        override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
          _isScanning.value = false
        }
        override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
          _isScanning.value = false
        }
      }
    discoveryListener = listener
    runCatching { manager.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener) }
      .onFailure { _isScanning.value = false }
  }

  fun stopDiscovery() {
    val listener = discoveryListener ?: return
    discoveryListener = null
    _isScanning.value = false
    runCatching { nsdManager?.stopServiceDiscovery(listener) }
  }

  fun startReceiver(deviceName: String) {
    if (serverSocket != null) return
    pairingToken = UUID.randomUUID().toString().replace("-", "").take(10)
    val ip = findLocalIpv4Address()
    _localHostIp.value = ip
    scope.launch {
      runCatching {
        val ss = ServerSocket(0)
        serverSocket = ss
        val port = ss.localPort
        _receiverPort.value = port
        val encodedName = java.net.URLEncoder.encode(deviceName.take(24), "UTF-8")
        _receiverPairingUri.value = "lifemate://pair?host=$ip&port=$port&name=$encodedName&token=$pairingToken"
        registerNsdService(deviceName, port)

        acceptJob =
          launch {
            while (!ss.isClosed) {
              val client = runCatching { ss.accept() }.getOrNull() ?: break
              launch { handleIncomingClient(client) }
            }
          }
      }.onFailure { e -> Log.w(TAG, "Receiver failed to start", e) }
    }
  }

  fun stopReceiver() {
    acceptJob?.cancel()
    acceptJob = null
    runCatching { serverSocket?.close() }
    serverSocket = null
    _receiverPort.value = null
    _receiverPairingUri.value = null
    registrationListener?.let { listener ->
      registrationListener = null
      runCatching { nsdManager?.unregisterService(listener) }
    }
  }

  fun sendFilesToPeer(
    peer: NearbyPeer,
    files: List<Triple<String, String, String>> // (fileName, mimeType, localPath)
  ) {
    files.forEach { (name, mime, path) ->
      val localFile = vaultEngine.resolveReadableFile(path) ?: return@forEach
      val jobId = UUID.randomUUID().toString()
      val job =
        TransferJob(
          id = jobId,
          fileName = name,
          mimeType = mime,
          totalBytes = localFile.length(),
          transferredBytes = 0L,
          speedBytesPerSec = 0L,
          etaSeconds = 0L,
          direction = TransferDirection.SEND,
          status = TransferStatus.QUEUED,
          peerName = peer.deviceName,
          peerHost = peer.host,
          peerPort = peer.port,
          localFilePath = path
        )
      upsertJob(job)
      launchSendJob(jobId)
    }
  }

  fun pauseTransfer(jobId: String) {
    pausedJobIds.add(jobId)
    updateJob(jobId) { it.copy(status = TransferStatus.PAUSED, speedBytesPerSec = 0L) }
  }

  fun resumeTransfer(jobId: String) {
    pausedJobIds.remove(jobId)
    cancelledJobIds.remove(jobId)
    val job = _transfers.value.firstOrNull { it.id == jobId } ?: return
    if (job.direction == TransferDirection.SEND && job.peerHost.isNotBlank() && job.peerPort > 0) {
      updateJob(jobId) { it.copy(status = TransferStatus.QUEUED, errorMessage = null) }
      launchSendJob(jobId)
    }
  }

  fun retryTransfer(jobId: String) {
    resumeTransfer(jobId)
  }

  fun cancelTransfer(jobId: String) {
    cancelledJobIds.add(jobId)
    pausedJobIds.remove(jobId)
    updateJob(jobId) { it.copy(status = TransferStatus.CANCELLED, speedBytesPerSec = 0L) }
  }

  fun clearHistory() {
    val active = _transfers.value.filter { it.status == TransferStatus.IN_PROGRESS || it.status == TransferStatus.QUEUED }
    _transfers.value = active
    saveHistory()
  }

  private fun launchSendJob(jobId: String) {
    scope.launch {
      sendSemaphore.withPermit {
        val currentJob = _transfers.value.firstOrNull { it.id == jobId } ?: return@withPermit
        if (cancelledJobIds.contains(jobId) || pausedJobIds.contains(jobId)) return@withPermit
        val sourceFile = vaultEngine.resolveReadableFile(currentJob.localFilePath)
        if (sourceFile == null || !sourceFile.exists()) {
          updateJob(jobId) { it.copy(status = TransferStatus.FAILED, errorMessage = "Local file missing") }
          return@withPermit
        }

        updateJob(jobId) { it.copy(status = TransferStatus.IN_PROGRESS, errorMessage = null) }
        val total = sourceFile.length()
        val startOffset = currentJob.transferredBytes.coerceIn(0L, total)

        runCatching {
          Socket().use { socket ->
            socket.connect(InetSocketAddress(currentJob.peerHost, currentJob.peerPort), 6000)
            socket.soTimeout = 15000
            val out = BufferedOutputStream(socket.getOutputStream(), 32 * 1024)
            val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
            val header =
              JSONObject().apply {
                put("jobId", jobId)
                put("fileName", currentJob.fileName)
                put("mimeType", currentJob.mimeType)
                put("totalBytes", total)
                put("offset", startOffset)
                put("senderName", android.os.Build.MODEL ?: "Sender")
              }
            out.write((header.toString() + "\n").toByteArray(Charsets.UTF_8))
            out.flush()

            val ackLine = reader.readLine() ?: error("No receiver ack")
            val ack = JSONObject(ackLine)
            if (!ack.optBoolean("ok", false)) error("Receiver rejected transfer")
            val agreedOffset = ack.optLong("offset", startOffset).coerceIn(0L, total)

            RandomAccessFile(sourceFile, "r").use { raf ->
              raf.seek(agreedOffset)
              val buf = ByteArray(32 * 1024)
              var sent = agreedOffset
              var windowBytes = 0L
              var windowStartMs = System.currentTimeMillis()
              while (sent < total) {
                if (cancelledJobIds.contains(jobId)) {
                  updateJob(jobId) { it.copy(status = TransferStatus.CANCELLED, speedBytesPerSec = 0L) }
                  return@withPermit
                }
                if (pausedJobIds.contains(jobId)) {
                  updateJob(jobId) { it.copy(transferredBytes = sent, status = TransferStatus.PAUSED, speedBytesPerSec = 0L) }
                  return@withPermit
                }
                val read = raf.read(buf)
                if (read <= 0) break
                out.write(buf, 0, read)
                sent += read
                windowBytes += read
                val now = System.currentTimeMillis()
                val elapsedMs = now - windowStartMs
                if (elapsedMs >= 200L || sent >= total) {
                  val speed = if (elapsedMs > 0L) (windowBytes * 1000L) / elapsedMs else 0L
                  val eta = if (speed > 0L) ((total - sent) / speed) else 0L
                  updateJob(jobId) {
                    it.copy(
                      transferredBytes = sent,
                      speedBytesPerSec = speed,
                      etaSeconds = eta,
                      status = TransferStatus.IN_PROGRESS
                    )
                  }
                  windowBytes = 0L
                  windowStartMs = now
                }
              }
              out.flush()
              updateJob(jobId) {
                it.copy(
                  transferredBytes = total,
                  speedBytesPerSec = 0L,
                  etaSeconds = 0L,
                  status = TransferStatus.COMPLETED
                )
              }
            }
          }
        }.onFailure { err ->
          if (!pausedJobIds.contains(jobId) && !cancelledJobIds.contains(jobId)) {
            updateJob(jobId) {
              it.copy(
                status = TransferStatus.FAILED,
                speedBytesPerSec = 0L,
                errorMessage = err.localizedMessage ?: "Transfer failed"
              )
            }
          }
        }
      }
    }
  }

  private fun handleIncomingClient(socket: Socket) {
    var receiveJobId = UUID.randomUUID().toString()
    runCatching {
      socket.use { s ->
        s.soTimeout = 15000
        val input = BufferedInputStream(s.getInputStream(), 32 * 1024)
        val headerLine = readLineFromStream(input) ?: return
        val header = JSONObject(headerLine)
        receiveJobId = header.optString("jobId", receiveJobId)
        val fileName = LocalFileVaultEngine.sanitizeFilename(header.optString("fileName", "received_file"))
        val mimeType = header.optString("mimeType", LocalFileVaultEngine.guessMimeFromExtension(fileName))
        val totalBytes = header.optLong("totalBytes", 0L).coerceAtLeast(0L)
        val requestedOffset = header.optLong("offset", 0L).coerceAtLeast(0L)
        val senderName = header.optString("senderName", s.inetAddress?.hostAddress ?: "Sender")

        val partFile = File(vaultEngine.receivedDir, "$receiveJobId.part")
        val existingOffset = if (requestedOffset > 0L && partFile.exists()) partFile.length().coerceAtMost(requestedOffset) else 0L

        val outAck = (JSONObject().apply {
          put("ok", true)
          put("offset", existingOffset)
        }.toString() + "\n").toByteArray(Charsets.UTF_8)
        s.getOutputStream().write(outAck)
        s.getOutputStream().flush()

        upsertJob(
          TransferJob(
            id = receiveJobId,
            fileName = fileName,
            mimeType = mimeType,
            totalBytes = totalBytes,
            transferredBytes = existingOffset,
            speedBytesPerSec = 0L,
            etaSeconds = 0L,
            direction = TransferDirection.RECEIVE,
            status = TransferStatus.IN_PROGRESS,
            peerName = senderName
          )
        )

        RandomAccessFile(partFile, "rw").use { raf ->
          raf.seek(existingOffset)
          val buf = ByteArray(32 * 1024)
          var received = existingOffset
          var windowBytes = 0L
          var windowStartMs = System.currentTimeMillis()
          while (received < totalBytes) {
            val maxRead = minOf(buf.size.toLong(), totalBytes - received).toInt()
            val read = input.read(buf, 0, maxRead)
            if (read <= 0) break
            raf.write(buf, 0, read)
            received += read
            windowBytes += read
            val now = System.currentTimeMillis()
            val elapsedMs = now - windowStartMs
            if (elapsedMs >= 200L || received >= totalBytes) {
              val speed = if (elapsedMs > 0L) (windowBytes * 1000L) / elapsedMs else 0L
              val eta = if (speed > 0L) ((totalBytes - received) / speed) else 0L
              updateJob(receiveJobId) {
                it.copy(
                  transferredBytes = received,
                  speedBytesPerSec = speed,
                  etaSeconds = eta,
                  status = TransferStatus.IN_PROGRESS
                )
              }
              windowBytes = 0L
              windowStartMs = now
            }
          }
        }

        if (partFile.length() >= totalBytes) {
          val finalFile = File(vaultEngine.receivedDir, "${UUID.randomUUID().toString().take(6)}_$fileName")
          partFile.renameTo(finalFile)
          updateJob(receiveJobId) {
            it.copy(
              transferredBytes = finalFile.length(),
              speedBytesPerSec = 0L,
              etaSeconds = 0L,
              status = TransferStatus.COMPLETED,
              localFilePath = finalFile.absolutePath
            )
          }
          onFileReceived(fileName, mimeType, finalFile.length(), finalFile.absolutePath)
        } else {
          updateJob(receiveJobId) { it.copy(status = TransferStatus.PAUSED, speedBytesPerSec = 0L) }
        }
      }
    }.onFailure { err ->
      updateJob(receiveJobId) {
        it.copy(
          status = TransferStatus.FAILED,
          speedBytesPerSec = 0L,
          errorMessage = err.localizedMessage ?: "Receive failed"
        )
      }
    }
  }

  private fun readLineFromStream(input: BufferedInputStream): String? {
    val bytes = mutableListOf<Byte>()
    while (true) {
      val b = input.read()
      if (b == -1) return if (bytes.isEmpty()) null else String(bytes.toByteArray(), Charsets.UTF_8)
      if (b == '\n'.code) return String(bytes.toByteArray(), Charsets.UTF_8)
      bytes.add(b.toByte())
      if (bytes.size > 8192) return null
    }
  }

  private fun registerNsdService(deviceName: String, port: Int) {
    val manager = nsdManager ?: return
    val serviceInfo =
      NsdServiceInfo().apply {
        serviceName = "LIFEMATE-${deviceName.take(18)}"
        serviceType = SERVICE_TYPE
        setPort(port)
      }
    val listener =
      object : NsdManager.RegistrationListener {
        override fun onServiceRegistered(info: NsdServiceInfo) {}
        override fun onRegistrationFailed(info: NsdServiceInfo, errorCode: Int) {}
        override fun onServiceUnregistered(info: NsdServiceInfo) {}
        override fun onUnregistrationFailed(info: NsdServiceInfo, errorCode: Int) {}
      }
    registrationListener = listener
    runCatching { manager.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, listener) }
  }

  private fun findLocalIpv4Address(): String {
    return runCatching {
      NetworkInterface.getNetworkInterfaces()?.toList()?.forEach { iface ->
        if (!iface.isLoopback && iface.isUp) {
          iface.inetAddresses.toList().forEach { addr ->
            if (addr is Inet4Address && !addr.isLoopbackAddress) {
              return addr.hostAddress ?: "127.0.0.1"
            }
          }
        }
      }
      "127.0.0.1"
    }.getOrDefault("127.0.0.1")
  }

  @Synchronized
  private fun upsertJob(job: TransferJob) {
    _transfers.value = listOf(job) + _transfers.value.filterNot { it.id == job.id }
    saveHistory()
  }

  @Synchronized
  private fun updateJob(jobId: String, transform: (TransferJob) -> TransferJob) {
    _transfers.value = _transfers.value.map { if (it.id == jobId) transform(it).copy(updatedAtMs = System.currentTimeMillis()) else it }
    saveHistory()
  }

  private fun saveHistory() {
    runCatching {
      val arr = JSONArray()
      _transfers.value.take(40).forEach { j ->
        arr.put(
          JSONObject().apply {
            put("id", j.id)
            put("fileName", j.fileName)
            put("mimeType", j.mimeType)
            put("totalBytes", j.totalBytes)
            put("transferredBytes", j.transferredBytes)
            put("direction", j.direction.name)
            put("status", j.status.name)
            put("peerName", j.peerName)
            put("peerHost", j.peerHost)
            put("peerPort", j.peerPort)
            if (!j.localFilePath.isNullOrBlank()) put("localFilePath", j.localFilePath)
            put("updatedAtMs", j.updatedAtMs)
          }
        )
      }
      historyFile.writeText(arr.toString())
    }
  }

  private fun loadHistory(): List<TransferJob> {
    if (!historyFile.exists()) return emptyList()
    return runCatching {
      val arr = JSONArray(historyFile.readText())
      buildList {
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          val rawStatus = TransferStatus.valueOf(o.optString("status", TransferStatus.COMPLETED.name))
          val restoredStatus =
            if (rawStatus == TransferStatus.IN_PROGRESS || rawStatus == TransferStatus.QUEUED) TransferStatus.PAUSED
            else rawStatus
          add(
            TransferJob(
              id = o.getString("id"),
              fileName = o.getString("fileName"),
              mimeType = o.optString("mimeType", "application/octet-stream"),
              totalBytes = o.optLong("totalBytes", 0L),
              transferredBytes = o.optLong("transferredBytes", 0L),
              speedBytesPerSec = 0L,
              etaSeconds = 0L,
              direction = TransferDirection.valueOf(o.optString("direction", TransferDirection.SEND.name)),
              status = restoredStatus,
              peerName = o.optString("peerName", "Device"),
              peerHost = o.optString("peerHost", ""),
              peerPort = o.optInt("peerPort", 0),
              localFilePath = o.optString("localFilePath").takeIf { it.isNotBlank() },
              updatedAtMs = o.optLong("updatedAtMs", 0L)
            )
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  companion object {
    private const val TAG = "FastShareMgr"
    private const val SERVICE_TYPE = "_lifemate._tcp."
  }
}
