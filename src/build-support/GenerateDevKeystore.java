private static int generateKeystore(File keystore) {
    IO.println("[dev-https] Generating keystore: " + keystore);

    return run("keytool",
            "-genkeypair",
            "-alias", "dev-https",
            "-keyalg", "RSA",
            "-keysize", "2048",
            "-storetype", "PKCS12",
            "-keystore", keystore.getAbsolutePath(),
            "-validity", "3650",
            "-dname", "CN=localhost",
            "-storepass", "changeit",
            "-keypass", "changeit");
}

private static int exportCertificate(File keystore, File certificateFile) {
    IO.println("[dev-https] Exporting certificate to: " + certificateFile.getAbsolutePath());

    return run(
            "keytool",
            "-exportcert",
            "-alias", "dev-https",
            "-keystore", keystore.getAbsolutePath(),
            "-storepass", "changeit",
            "-rfc",
            "-file", certificateFile.getAbsolutePath());
}

private static int generateTruststore(File certificateFile, File truststore) {
    System.out.println("[dev-https] Creating truststore: " + truststore);

    return run(
            "keytool",
            "-importcert",
            "-alias", "dev-https",
            "-file", certificateFile.getAbsolutePath(),
            "-keystore", truststore.getAbsolutePath(),
            "-storetype", "PKCS12",
            "-storepass", "changeit",
            "-noprompt");
}

public static void main(String[] args) {
    var certificationsDirectory = new File("target/certs");
    var keystore = new File(certificationsDirectory, "keystore-dev.p12");
    var exportedCertificate = new File(certificationsDirectory, "dev-https-cert.pem");
    var truststore = new File(certificationsDirectory, "truststore-dev.p12");

    if (certificationsDirectory.mkdirs()) {
        IO.println("Created directories for the certifications.");
    }

    if (keystore.exists() && truststore.exists()) {
        IO.println("[dev-https] Keystore + truststore already exist — skipping.");
        return;
    }

    IO.println("[dev-https] Preparing development HTTPS materials...");


    if (!keystore.exists()) {
        IO.println("Generating dev keystore...");
        var exitCode = generateKeystore(keystore);
        if (exitCode != 0) {
            IO.println("keytool failed to generate keystore with exit code " + exitCode);
            System.exit(exitCode);
        }
    }

    IO.println("Exporting certificate...");
    var exitCode = exportCertificate(keystore, exportedCertificate);
    if (exitCode != 0) {
        IO.println("keytool failed to export certificate with exit code " + exitCode);
        System.exit(exitCode);
    }

    IO.println("Generating dev truststore...");
    exitCode = generateTruststore(exportedCertificate, truststore);
    if (exitCode != 0) {
        IO.println("keytool failed to generate truststore with exit code " + exitCode);
        System.exit(exitCode);
    }

    IO.println("Keystore and truststore ready.");
}

private static int run(String... command) {
    ProcessBuilder processBuilder = new ProcessBuilder(command);
    processBuilder.inheritIO();
    try {
        var process = processBuilder.start();
        return process.waitFor();
    } catch (IOException e) {
        IO.println("Failed to start keytool: " + e.getMessage());
        return -1;
    } catch (InterruptedException e) {
        IO.println("Keytool was interrupted: " + e.getMessage());
        return -1;
    }
}
