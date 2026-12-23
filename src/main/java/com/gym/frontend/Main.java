package com.gym.frontend;

import org.apache.catalina.startup.Tomcat;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.DispatcherServlet;
import java.nio.file.Files;

public class Main {
    public static void main(String[] args) throws Exception {
        var server = new Tomcat();
        server.setPort(Integer.getInteger("ui.port", 8081));
        server.getConnector().setProperty("address", "127.0.0.1");
        var context = server.addContext("", Files.createDirectories(java.nio.file.Path.of("target/web")).toAbsolutePath().toString());
        context.setParentClassLoader(Main.class.getClassLoader());
        context.setRequestCharacterEncoding("UTF-8");
        context.setSessionTimeout(15);
        context.setSessionCookieName("GYM_UI");
        var spring = new AnnotationConfigWebApplicationContext();
        spring.register(WebConfig.class);
        Tomcat.addServlet(context, "mvc", new DispatcherServlet(spring)).setLoadOnStartup(1);
        context.addServletMappingDecoded("/", "mvc");
        server.start();
        server.getServer().await();
    }
}