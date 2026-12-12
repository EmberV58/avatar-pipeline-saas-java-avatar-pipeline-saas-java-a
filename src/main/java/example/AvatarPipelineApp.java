package example;

import java.nio.file.Files;
import java.io.ByteArrayInputStream;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.nio.file.Path;

public final class AvatarPipelineApp {
    private AvatarPipelineApp() {}

    public static void main(String[] args) throws Exception {
        if (args.length != 4) throw new IllegalArgumentException("tenant user email image-file are required");
        String tenant = args[0], user = args[1], email = args[2];
        Path file = Path.of(args[3]);
        byte[] bytes = Files.readAllBytes(file);
        String decision = AvatarDecision.choose(tenant, user, file.getFileName().toString(), bytes);
        InfraiClient client = new InfraiClient(System.getenv("INFRAI_API_KEY"));
        BufferedImage source = ImageIO.read(new ByteArrayInputStream(bytes));
        if (source == null) throw new IllegalArgumentException("unsupported avatar image");
        int side = Math.min(source.getWidth(), source.getHeight());
        String uploaded = client.upload(bytes, file.getFileName().toString());
        String cropped = client.crop(uploaded, (source.getWidth() - side) / 2,
                (source.getHeight() - side) / 2, side, side);
        String optimized = client.compress(cropped);
        client.updateUser(user, optimized, decision + "-" + email);
        System.out.println("avatar updated for " + email + ": " + optimized);
    }
}
