package com.example.game.network

import java.util.PriorityQueue

/** Port of jaggrab.net.FileDescriptor */
data class FileDescriptor(
  val type: Int,
  val file: Int,
) {
  override fun toString(): String = "idx=$type file=$file"
}

/** Port of jaggrab.net.service.ServiceRequest */
object ServiceConstants {
  const val SERVICE_GAME = 14
  const val SERVICE_ONDEMAND = 15
  const val CHUNK_LENGTH = 500
  const val DEFAULT_PORT_GAME = 43594
  const val DEFAULT_PORT_JAGGRAB = 43595
  const val DEFAULT_PORT_HTTP = 8080
}

/** Port of jaggrab.net.ondemand.OnDemandRequest with exact priority values & compareTo */
data class OnDemandRequest(
  val id: Long,
  val fileDescriptor: FileDescriptor,
  val priority: Priority,
  val requestedAtTick: Long,
  val simulatedSizeBytes: Int,
) : Comparable<OnDemandRequest> {

  enum class Priority(val intValue: Int) {
    HIGH(1),
    MEDIUM(2),
    LOW(3),
  }

  override fun compareTo(other: OnDemandRequest): Int {
    // Matches Java PriorityQueue ordering where smaller intValue (HIGH=1) is served first
    return this.priority.intValue.compareTo(other.priority.intValue)
  }
}

data class OnDemandChunk(
  val requestId: Long,
  val descriptor: FileDescriptor,
  val priority: OnDemandRequest.Priority,
  val totalLength: Int,
  val chunkIndex: Int,
  val chunkCount: Int,
  val payloadLength: Int,
)

data class JagGrabRequest(
  val path: String,
  val tick: Long,
  val status: String,
  val bytesServed: Int,
)

data class PipelineStage(
  val name: String,
  val classRef: String,
  val active: Boolean,
  val packetsHandled: Long,
)

data class NetTelemetrySnapshot(
  val serviceGameActive: Boolean = true,
  val serviceOnDemandActive: Boolean = true,
  val pendingRequests: List<OnDemandRequest> = emptyList(),
  val recentChunks: List<OnDemandChunk> = emptyList(),
  val recentJagGrab: List<JagGrabRequest> = emptyList(),
  val totalBytesServed: Long = 0L,
  val totalRequestsCompleted: Long = 0L,
  val totalChunksSent: Long = 0L,
  val stages: List<PipelineStage> = emptyList(),
)

/**
 * Simulates the Netty 4.1.8 JAGGRAB / OnDemand / HTTP FileServer pipeline from the user's attached source:
 * ServiceRequestDecoder -> OnDemandRequestDecoder -> RequestDispatcher -> OnDemandRequestWorker -> OnDemandResponseEncoder
 */
class JagGrabService {
  private val queue = PriorityQueue<OnDemandRequest>()
  private val recentChunks = ArrayDeque<OnDemandChunk>(18)
  private val recentJagGrab = ArrayDeque<JagGrabRequest>(12)
  private var nextRequestId = 1L

  private var decodedCount = 0L
  private var dispatchedCount = 0L
  private var encodedChunks = 0L
  private var completedCount = 0L
  private var bytesServed = 0L

  val knownCacheFiles = listOf(
    FileDescriptor(0, 1) to 1840, // title.jag
    FileDescriptor(0, 2) to 4620, // config.jag
    FileDescriptor(0, 5) to 2310, // versionlist.jag
    FileDescriptor(1, 381) to 1240, // model #381
    FileDescriptor(1, 4151) to 2910, // whip model
    FileDescriptor(2, 128) to 3800, // animation seq
    FileDescriptor(3, 51) to 1600, // midi
    FileDescriptor(4, 1288) to 6450, // Lumbridge map region
  )

  init {
    enqueueJagGrab("/crc", 0L)
    enqueueJagGrab("/config", 0L)
    enqueueOnDemand(FileDescriptor(0, 2), OnDemandRequest.Priority.HIGH, 0L, 1480)
  }

  fun enqueueOnDemand(
    descriptor: FileDescriptor,
    priority: OnDemandRequest.Priority,
    tick: Long,
    sizeBytes: Int = knownCacheFiles.firstOrNull { it.first == descriptor }?.second ?: 1450,
  ): OnDemandRequest {
    val req = OnDemandRequest(nextRequestId++, descriptor, priority, tick, sizeBytes)
    queue.offer(req)
    decodedCount++
    dispatchedCount++
    return req
  }

  fun enqueueJagGrab(path: String, tick: Long): JagGrabRequest {
    val size = when {
      path.contains("crc") -> 36
      path.contains("title") -> 4120
      path.contains("config") -> 9840
      path.contains("version") -> 2150
      else -> 1280
    }
    val entry = JagGrabRequest(path, tick, "200 OK (served)", size)
    recentJagGrab.addFirst(entry)
    while (recentJagGrab.size > 10) recentJagGrab.removeLast()
    decodedCount++
    dispatchedCount++
    completedCount++
    bytesServed += size
    return entry
  }

  /** Called every 600ms server tick to drain up to 2 chunks per tick like OnDemandRequestWorker (CHUNK_LENGTH = 500) */
  fun processTick(): List<OnDemandChunk> {
    val emitted = mutableListOf<OnDemandChunk>()
    val req = queue.poll() ?: return emitted
    val chunkCount = ((req.simulatedSizeBytes + ServiceConstants.CHUNK_LENGTH - 1) / ServiceConstants.CHUNK_LENGTH).coerceAtLeast(1)
    for (idx in 0 until chunkCount) {
      val start = idx * ServiceConstants.CHUNK_LENGTH
      val len = (req.simulatedSizeBytes - start).coerceAtMost(ServiceConstants.CHUNK_LENGTH)
      val chunk = OnDemandChunk(
        requestId = req.id,
        descriptor = req.fileDescriptor,
        priority = req.priority,
        totalLength = req.simulatedSizeBytes,
        chunkIndex = idx,
        chunkCount = chunkCount,
        payloadLength = len,
      )
      recentChunks.addFirst(chunk)
      while (recentChunks.size > 18) recentChunks.removeLast()
      emitted.add(chunk)
      encodedChunks++
      bytesServed += len
    }
    completedCount++
    return emitted
  }

  fun snapshot(): NetTelemetrySnapshot =
    NetTelemetrySnapshot(
      pendingRequests = queue.toList().sortedBy { it.priority.intValue },
      recentChunks = recentChunks.toList(),
      recentJagGrab = recentJagGrab.toList(),
      totalBytesServed = bytesServed,
      totalRequestsCompleted = completedCount,
      totalChunksSent = encodedChunks,
      stages = listOf(
        PipelineStage("Service Handshake", "ServiceRequestDecoder (14/15)", true, 2L),
        PipelineStage("JAGGRAB Decoder", "JagGrabRequestDecoder", true, recentJagGrab.size.toLong()),
        PipelineStage("OnDemand Decoder", "OnDemandRequestDecoder", true, decodedCount),
        PipelineStage("Priority Dispatcher", "RequestDispatcher (H/M/L)", true, dispatchedCount),
        PipelineStage("Cache Worker", "OnDemandRequestWorker (500B)", true, completedCount),
        PipelineStage("Response Encoder", "OnDemandResponseEncoder", true, encodedChunks),
      ),
    )
}
