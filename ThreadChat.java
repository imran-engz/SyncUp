import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Represents a sub-thread of replies attached to a parent message.
 * Encapsulates the parent message and an ordered list of replies.
 *
 * Used by Client to support Feature 2: Parallel Thread Conversations.
 */
public class ThreadChat {

    private final String parentMessage;
    private final List<String> replies;

    public ThreadChat(String parentMessage) {
        this.parentMessage = parentMessage;
        this.replies = new ArrayList<>();
    }

    /** The original message that spawned this thread. */
    public String getParentMessage() { return parentMessage; }

    /** Add a reply to this thread. Null/empty replies are ignored. */
    public void addReply(String reply) {
        if (reply != null && !reply.trim().isEmpty()) {
            replies.add(reply);
        }
    }

    /** Returns an unmodifiable view of all replies in order. */
    public List<String> getReplies() {
        return Collections.unmodifiableList(replies);
    }

    /** Convenience — number of replies in this thread. */
    public int getReplyCount() { return replies.size(); }
}
