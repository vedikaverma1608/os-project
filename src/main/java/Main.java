import java.util.Scanner;
import java.io.File;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

public class Main {

    private static List<String> parseArguments(String input) {
        List<String> args = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        boolean inSingleQuotes = false;
        boolean inDoubleQuotes = false;
        boolean escaped = false;

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);

            if (escaped) {
                current.append(c);
                escaped = false;
                continue;
            }

            if (inSingleQuotes) {
                if (c == '\'') {
                    inSingleQuotes = false;
                } else {
                    current.append(c);
                }
                continue;
            }

            if (inDoubleQuotes) {

                if (c == '"') {
                    inDoubleQuotes = false;
                    continue;
                }

                if (c == '\\') {

                    if (i + 1 < input.length()) {

                        char next = input.charAt(i + 1);

                        if (next == '\\'
                                || next == '"'
                                || next == '$'
                                || next == '`') {

                            current.append(next);
                            i++;
                            continue;
                        }
                    }

                    current.append('\\');
                    continue;
                }

                current.append(c);
                continue;
            }

            if (c == '\'') {
                inSingleQuotes = true;
                continue;
            }

            if (c == '"') {
                inDoubleQuotes = true;
                continue;
            }

            if (c == '\\') {
                escaped = true;
                continue;
            }

            if (c == ' ') {
                if (current.length() > 0) {
                    args.add(current.toString());
                    current.setLength(0);
                }
                continue;
            }

            current.append(c);
        }

        if (current.length() > 0) {
            args.add(current.toString());
        }

        return args;
    }

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);

        File currentDirectory =
                new File(System.getProperty("user.dir"));

        while (true) {

            System.out.print("$ ");
            System.out.flush();

            String input = scanner.nextLine();

            if (input.equals("exit")) {
                break;
            }

            if (input.equals("pwd")) {
                System.out.println(currentDirectory.getAbsolutePath());
                continue;
            }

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

            if (input.startsWith("echo ")) {

                List<String> echoArgs =
                        parseArguments(input.substring(5));

                System.out.println(
                        String.join(" ", echoArgs));

                continue;
            }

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

            List<String> partsList = parseArguments(input);

            if (partsList.isEmpty()) {
                continue;
            }

            String[] parts =
                    partsList.toArray(new String[0]);

            String path = System.getenv("PATH");
            String[] directories = path.split(":");

            boolean found = false;

            for (String dir : directories) {

                File file = new File(dir, parts[0]);

                if (file.exists() && file.canExecute()) {

                    try {

                        ProcessBuilder pb =
                                new ProcessBuilder(parts);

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