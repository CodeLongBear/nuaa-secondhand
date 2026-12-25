import java.net.*;
import java.nio.file.*;

class Demo {
    public static void main(String[] args) throws Exception {
        for (int port : new int[]{16379, 18081}) {
            try (ServerSocket check = new ServerSocket(port, 1, InetAddress.getByName("127.0.0.1"))) {
                check.setReuseAddress(false);
            }
        }
        Path local = Path.of("../../tools/redis/redis-server.exe").toAbsolutePath().normalize();
        String redis = Files.isRegularFile(local) ? local.toString() : "redis-server.exe";
        Path dir = Files.createTempDirectory("campus-redis-");
        Process cache = new ProcessBuilder(redis, "--bind", "127.0.0.1", "--port", "16379",
                "--appendonly", "no", "--save", "900", "1000000")
                .directory(dir.toFile()).redirectErrorStream(true)
                .redirectOutput(dir.resolve("redis.log").toFile()).start();
        Runtime.getRuntime().addShutdownHook(new Thread(cache::destroy));
        try {
            Thread.sleep(1000);
            if (!cache.isAlive()) throw new IllegalStateException("Check " + dir.resolve("redis.log"));
            System.out.println("Open http://127.0.0.1:18081/ after startup. Press Ctrl+C to stop.");
            Process server = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java.exe").toString(),
                    "-jar", "campus.jar", "--spring.profiles.active=demo").inheritIO().start();
            Runtime.getRuntime().addShutdownHook(new Thread(server::destroy));
            server.waitFor();
        } finally {
            cache.destroy();
        }
    }
}
