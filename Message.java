import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Immutable-core message model.
 * Extended from the original to include:
 *   - scamResult: result from the AI Firewall scan
 *   - threads: list of sub-thread conversations attached to this message
 *
 * Sender and content remain final (immutable after construction).
 * Scam result and threads are mutable state attached post-construction.
 */
public final class Message {

    private final String  messageId;
    private final String  sender;
    private final String  content;
    private final Instant timestamp;

    // Added: AI Firewall result (set after scam scan)
    private ScanResult scanResult;

    // Added: Sub-threads attached to this message
    private final List<ThreadChat> threads;

    public Message(String sender, String content) {
        this.messageId  = UUID.randomUUID().toString();
        this.sender     = sender;
        this.content    = content;
        this.timestamp  = Instant.now();
        this.threads    = new ArrayList<>();
        this.scanResult = ScanResult.safe(); // default: safe until scanned
    }

    // ── Getters ────────────────────────────────────────────────────

    public String    getMessageId() { return messageId; }
    public String    getSender()    { return sender; }
    public String    getContent()   { return content; }
    public Instant   getTimestamp() { return timestamp; }
    public ScanResult getScanResult(){ return scanResult; }

    /** Returns an unmodifiable view of threads attached to this message. */
    public List<ThreadChat> getThreads() { return Collections.unmodifiableList(threads); }

    // ── Mutators ───────────────────────────────────────────────────

    /** Sets the AI Firewall scan result for this message. */
    public void setScanResult(ScanResult result) {
        this.scanResult = result != null ? result : ScanResult.safe();
    }

    /** Adds a new sub-thread to this message. */
    public void addThread(ThreadChat thread) {
        if (thread != null) threads.add(thread);
    }

    // ── Helpers ────────────────────────────────────────────────────

    public boolean isSafe()       { return scanResult.getLevel() == ThreatLevel.SAFE; }
    public boolean isSuspicious() { return scanResult.getLevel() == ThreatLevel.SUSPICIOUS; }
    public boolean isDangerous()  { return scanResult.getLevel() == ThreatLevel.DANGEROUS; }

    @Override
    public String toString() {
        return "[" + timestamp + "] " + sender + " (" + messageId + "): " + content
                + " | " + scanResult.getLevel().getLabel();
    }
}
