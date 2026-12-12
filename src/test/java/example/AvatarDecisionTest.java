package example;

public final class AvatarDecisionTest {
    public static void main(String[] args) {
        String selected = AvatarDecision.choose("school-a", "user-42", "portrait.jpg", new byte[] {1, 2, 3});
        if (!selected.equals("school-a/user-42/avatar-square")) throw new AssertionError(selected);
        try {
            AvatarDecision.choose("school-a", "user-42", "portrait.jpg", new byte[0]);
            throw new AssertionError("empty image should be rejected");
        } catch (IllegalArgumentException expected) {
            System.out.println("avatar decision test passed");
        }
    }
}
