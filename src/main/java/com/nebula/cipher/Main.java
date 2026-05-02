package com.nebula.cipher;

import org.apache.catalina.Context;
import org.apache.catalina.WebResourceRoot;
import org.apache.catalina.startup.Tomcat;
import org.apache.catalina.webresources.DirResourceSet;
import org.apache.catalina.webresources.StandardRoot;

import java.io.File;

/**
 * Lance Tomcat 10 embarqué — sans Spring Boot.
 * Commandes :
 *   mvn clean package
 *   java -jar target/nebula-cipher.jar
 */
public class Main {

    public static void main(String[] args) throws Exception {

        // ---- Localiser src/main/webapp ----
        // Quand on lance depuis le répertoire du projet :
        //   java -jar target/nebula-cipher.jar  →  répertoire courant = racine projet
        File webappDir = new File("src/main/webapp");
        if (!webappDir.exists()) {
            // Fallback : si lancé depuis target/
            webappDir = new File("../src/main/webapp");
        }
        if (!webappDir.exists()) {
            System.err.println("ERREUR : dossier src/main/webapp introuvable.");
            System.err.println("Lancez la commande depuis la racine du projet :");
            System.err.println("  cd nebula-cipher2");
            System.err.println("  java -jar target/nebula-cipher.jar");
            System.exit(1);
        }

        String webappPath = webappDir.getAbsolutePath();
        System.out.println("Webapp : " + webappPath);

        // ---- Configurer Tomcat 10 ----
        Tomcat tomcat = new Tomcat();
        tomcat.setPort(8080);
        tomcat.getConnector(); // obligatoire pour initialiser le connecteur

        // Enregistrer le contexte racine "/"
        Context ctx = tomcat.addWebapp("", webappPath);
        ctx.setReloadable(false);

        // Ajouter target/classes dans le classpath du contexte web
        // pour que Spring trouve les @Controller, @Service, etc.
        File classesDir = new File("target/classes");
        if (classesDir.exists()) {
            WebResourceRoot resources = new StandardRoot(ctx);
            resources.addPreResources(
                new DirResourceSet(resources, "/WEB-INF/classes",
                                   classesDir.getAbsolutePath(), "/")
            );
            ctx.setResources(resources);
        }

        tomcat.start();

        System.out.println("\n╔══════════════════════════════════════════╗");
        System.out.println("║    🚀  NEBULA CIPHER  DÉMARRÉ  🚀        ║");
        System.out.println("║  Ouvrir : http://localhost:8080           ║");
        System.out.println("╚══════════════════════════════════════════╝\n");

        tomcat.getServer().await();
    }
}
