import java.util.Scanner;
import java.io.File;
import java.io.BufferedReader;
import java.io.InputStreamReader;

public class Main {

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);

        File currentDirectory =
                new File(System.getProperty("user.dir"));

        while (true) {

            System.out.print("$ ");
            System.out.flush();

            String input = scanner.nextLine();

            // exit
            if (input.equals("exit")) {
                break;
            }

            // pwd
            if (input.equals("pwd")) {
                System.out.println(currentDirectory.getAbsolutePath());
                continue;
            }

            // cd
            if (input.startsWith("cd ")) {

                String pathArg = input.substring(3);
                File target;

                if (pathArg.equals("~")) {

                    target = new File(System.getenv("HOME"));

                } else if (new File(pathArg).isAbsolute()) {

                    target = new File(pathArg);

                } else {

                    target = new File(currentDirectory, pathArg);
                }

                if (target.exists() && target.isDirectory()) {

                    try {
                        currentDirectory = target.getCanonicalFile();
                    } catch (Exception e) {
                        currentDirectory = target;
                    }

                } else {

                    System.out.println(
                            "cd: " + pathArg +
                            ": No such file or directory");
                }

                continue;
            }

            // echo
            if (input.startsWith("echo ")) {
                System.out.println(input.substring(5));
                continue;
            }

            // type
            if (input.startsWith("type ")) {

                String command = input.substring(5);

                if (command.equals("echo")
                        || command.equals("exit")
                        || command.equals("type")
                        || command.equals("pwd")
                        || command.equals("cd")) {

                    System.out.println(command + " is a shell builtin");
                    continue;
                }

                String path = System.getenv("PATH");
                String[] directories = path.split(":");

                boolean found = false;

                for (String dir : directories) {

                    File file = new File(dir, command);

                    if (file.exists() && file.canExecute()) {

                        System.out.println(
                                command + " is " +
                                file.getAbsolutePath());

                        found = true;
                        break;
                    }
                }

                if (!found) {
                    System.out.println(command + ": not found");
                }

                continue;
            }

            // Run external programs
            String[] parts = input.split(" ");

            String path = System.getenv("PATH");
            String[] directories = path.split(":");

            boolean found = false;

            for (String dir : directories) {

                File file = new File(dir, parts[0]);

                if (file.exists() && file.canExecute()) {

                    try {

                        ProcessBuilder pb = new ProcessBuilder(parts);
                        pb.directory(currentDirectory);

                        Process process = pb.start();

                        BufferedReader reader =
                                new BufferedReader(
                                        new InputStreamReader(
                                                process.getInputStream()));

                        String line;

                        while ((line = reader.readLine()) != null) {
                            System.out.println(line);
                        }

                        process.waitFor();

                    } catch (Exception e) {
                        e.printStackTrace();
                    }

                    found = true;
                    break;
                }
            }

            if (!found) {
                System.out.println(input + ": command not found");
            }
        }

        scanner.close();
    }
}