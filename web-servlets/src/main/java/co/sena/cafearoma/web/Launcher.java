package co.sena.cafearoma.web;
import org.apache.catalina.startup.Tomcat;
import java.nio.file.Path;
public final class Launcher {
    public static void main(String[] args) throws Exception {
        Tomcat tomcat = new Tomcat();
        tomcat.setPort(Integer.parseInt(System.getenv().getOrDefault("PORT", "8081")));
        tomcat.setBaseDir("target/tomcat"); tomcat.getConnector();
        var context = tomcat.addWebapp("", Path.of("src/main/webapp").toAbsolutePath().toString());
        context.setParentClassLoader(Launcher.class.getClassLoader());
        tomcat.start(); tomcat.getServer().await();
    }
}
