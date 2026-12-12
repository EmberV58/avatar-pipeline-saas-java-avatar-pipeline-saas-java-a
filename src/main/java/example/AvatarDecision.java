package example;

public final class AvatarDecision {
    private AvatarDecision() {}

    public static String choose(String tenantId, String userId, String filename, byte[] file) {
        if (tenantId == null || tenantId.isBlank() || userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("tenant and user are required");
        }
        if (filename == null || filename.isBlank() || file == null || file.length == 0) {
            throw new IllegalArgumentException("an avatar image is required");
        }
        return tenantId + "/" + userId + "/avatar-square";
    }
}
