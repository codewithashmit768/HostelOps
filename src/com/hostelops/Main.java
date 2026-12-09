package com.hostelops;

import com.hostelops.config.AppConfig;
import com.hostelops.dao.DaoFactory;
import com.hostelops.gui.WardenConsole;
import com.hostelops.model.Complaint;
import com.hostelops.service.DataSeeder;
import com.hostelops.util.ActivityLogger;
import com.hostelops.web.WebServer;

import java.awt.GraphicsEnvironment;
import java.nio.file.Path;

/**
 * Entry point.
 *
 *   java ... com.hostelops.Main            -> website + Swing warden console
 *   java ... com.hostelops.Main web        -> website only
 *   java ... com.hostelops.Main swing      -> Swing warden console only
 *   add --demo to run without MySQL (in-memory data)
 */
public class Main {

    public static void main(String[] args) throws Exception {
        String mode = "both";
        AppConfig config = AppConfig.load(Path.of(AppConfig.DEFAULT_FILE));
        for (String a : args) {
            switch (a.toLowerCase()) {
                case "web", "swing", "both" -> mode = a.toLowerCase();
                case "--demo" -> config.set("app.demoMode", "true");
                default -> System.out.println("Unknown argument ignored: " + a);
            }
        }

        printBanner();
        ActivityLogger.init(config.logFile());
        Complaint.setSlaUnit(config.slaUnit());

        DaoFactory dao = DaoFactory.create(config);
        System.out.println("[DB] Storage: " + dao.describe());
        if (config.seedDemoData()) {
            new DataSeeder(dao).seedIfEmpty();
        }

        HostelApp app = new HostelApp(config, dao);
        app.escalation().start(config.escalationIntervalSeconds());

        if (!mode.equals("swing")) {
            WebServer web = new WebServer(app);
            web.start();
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                web.stop();
                app.escalation().stop();
                System.out.println("[App] Stopped");
            }));
        }
        if (!mode.equals("web")) {
            if (GraphicsEnvironment.isHeadless()) {
                System.out.println("[GUI] No display available, Swing console not started");
            } else {
                WardenConsole.launch(app, mode.equals("swing"));
            }
        }
    }

    private static void printBanner() {
        System.out.println("==============================================");
        System.out.println("  HostelOps - Hostel Operations & Service Mgmt");
        System.out.println("==============================================");
    }
}
