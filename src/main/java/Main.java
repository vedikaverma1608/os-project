import java.util.Scanner;
import java.io.File;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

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
                        if (next == '\\' || next == '"' || next == '$' || next == '`') {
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

            if (c == '\'') { inSingleQuotes = true; continue; }
            if (c == '"') { inDoubleQuotes = true; continue; }
            if (c == '\\') { escaped = true; continue; }
            if (c == ' ') {
                if (current.length() > 0) {
                    args.add(current.toString());
                    current.setLength(0);
                }
                continue;
            }
            current.append(c);
        }

        if (current.length() > 0) args.add(current.toString());
        return args;
    }

    private static File getOutputFile(File currentDirectory, String redirectFile) {
        File file = new File(redirectFile);
        if (file.isAbsolute()) return file;
        return new File(currentDirectory, redirectFile);
    }

    private static String[] splitRedirection(String input) {
        String cmd = input;
        String stdoutFile = null;
        String stderrFile = null;
        boolean appendStdout = false;
        boolean appendStderr = false;

        int idx2errApp = cmd.indexOf(" 2>> ");
        if (idx2errApp != -1) {
            stderrFile = cmd.substring(idx2errApp + 5).trim();
            cmd = cmd.substring(0, idx2errApp);
            appendStderr = true;
        } else {
            int idx2err = cmd.indexOf(" 2> ");
            if (idx2err != -1) {
                stderrFile = cmd.substring(idx2err + 4).trim();
                cmd = cmd.substring(0, idx2err);
            }
        }

        int idxApp1 = cmd.indexOf(" 1>> ");
        int idxApp2 = cmd.indexOf(" >> ");

        if (idxApp1 != -1 && (idxApp2 == -1 || idxApp1 < idxApp2)) {
            stdoutFile = cmd.substring(idxApp1 + 5).trim();
            cmd = cmd.substring(0, idxApp1);
            appendStdout = true;
        } else if (idxApp2 != -1) {
            stdoutFile = cmd.substring(idxApp2 + 4).trim();
            cmd = cmd.substring(0, idxApp2);
            appendStdout = true;
        } else {
            int idx1 = cmd.indexOf(" 1> ");
            int idx2 = cmd.indexOf(" > ");
            if (idx1 != -1 && (idx2 == -1 || idx1 < idx2)) {
                stdoutFile = cmd.substring(idx1 + 4).trim();
                cmd = cmd.substring(0, idx1);
            } else if (idx2 != -1) {
                stdoutFile = cmd.substring(idx2 + 3).trim();
                cmd = cmd.substring(0, idx2);
            }
        }

        return new String[] { cmd, stdoutFile, stderrFile, appendStdout ? "1" : "0", appendStderr ? "1" : "0" };
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        File currentDirectory = new File(System.getProperty("user.dir"));

        Map<Integer, Process> jobs = new LinkedHashMap<>();
        Map<Integer, String> jobNames = new LinkedHashMap<>();
        int nextJobId = 1;

        while (true) {
            System.out.print("$ ");
            System.out.flush();

            String input = scanner.nextLine();

            String[] redirParts = splitRedirection(input);
            input = redirParts[0].trim();
            String redirectFile = redirParts[1];
            String stderrFile = redirParts[2];
            boolean appendStdout = redirParts[3].equals("1");
            boolean appendStderr = redirParts[4].equals("1");
            boolean redirect = redirectFile != null;
            boolean redirectErr = stderrFile != null;

            if (input.equals("exit")) break;

            if (input.equals("jobs")) {
                try { Thread.sleep(100); } catch (Exception e) {}

                List<Integer> allIds = new ArrayList<>(jobs.keySet());
                List<Integer> doneIds = new ArrayList<>();
                for (int id : allIds) {
                    if (!jobs.get(id).isAlive()) doneIds.add(id);
                }

                List<Integer> runningIds = new ArrayList<>();
                for (int id : allIds) {
                    if (!doneIds.contains(id)) runningIds.add(id);
                }

                for (int id : runningIds) {
                    System.out.println("[" + id + "]  Running                 " + jobNames.get(id) + " &");
                }
                for (int i = 0; i < runningIds.size(); i++) {
                    int id = runningIds.get(i);
                    String marker;
                    if (doneIds.size() == 0) {
                    if (i == runningIds.size() - 1) marker = "+";
                    else if (i == runningIds.size() - 2) marker = "-";
                    else marker = " ";
            } else {
                if (i == runningIds.size() - 1) marker = "-";
                else marker = " ";
             }
            System.out.println("[" + id + "]" + marker + "  Running                 " + jobNames.get(id) + " &");
        }

                for (int id : doneIds) {
                    System.out.println("[" + id + "]+  Done                 " + jobNames.get(id));
                    jobs.remove(id);
                    jobNames.remove(id);
                }
                continue;
            }

            if (input.equals("pwd")) {
                String output = currentDirectory.getAbsolutePath();
                if (redirect) {
                    try (PrintWriter w = new PrintWriter(new FileWriter(getOutputFile(currentDirectory, redirectFile), appendStdout))) {
                        w.println(output);
                    } catch (Exception e) { e.printStackTrace(); }
                } else {
                    System.out.println(output);
                }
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
                    try { currentDirectory = target.getCanonicalFile(); }
                    catch (Exception e) { currentDirectory = target; }
                } else {
                    System.out.println("cd: " + pathArg + ": No such file or directory");
                }
                continue;
            }

            if (input.startsWith("echo ")) {
                List<String> echoArgs = parseArguments(input.substring(5));
                String output = String.join(" ", echoArgs);

                if (redirectErr) {
                    try {
                        File f = getOutputFile(currentDirectory, stderrFile);
                        if (!appendStderr) f.createNewFile();
                        else new FileWriter(f, true).close();
                    } catch (Exception e) { e.printStackTrace(); }
                }

                if (redirect) {
                    try (PrintWriter w = new PrintWriter(new FileWriter(getOutputFile(currentDirectory, redirectFile), appendStdout))) {
                        w.println(output);
                    } catch (Exception e) { e.printStackTrace(); }
                } else {
                    System.out.println(output);
                }
                continue;
            }

            if (input.startsWith("type ")) {
                String command = input.substring(5);
                if (command.equals("echo") || command.equals("exit") || command.equals("type")
                        || command.equals("pwd") || command.equals("cd") || command.equals("jobs")) {
                    System.out.println(command + " is a shell builtin");
                    continue;
                }
                String path = System.getenv("PATH");
                boolean found = false;
                for (String dir : path.split(":")) {
                    File file = new File(dir, command);
                    if (file.exists() && file.canExecute()) {
                        System.out.println(command + " is " + file.getAbsolutePath());
                        found = true;
                        break;
                    }
                }
                if (!found) System.out.println(command + ": not found");
                continue;
            }

            List<String> partsList = parseArguments(input);
            if (partsList.isEmpty()) continue;

            boolean background = false;
            if (partsList.get(partsList.size() - 1).equals("&")) {
                background = true;
                partsList.remove(partsList.size() - 1);
            }

            String[] parts = partsList.toArray(new String[0]);

            String path = System.getenv("PATH");
            boolean found = false;

            for (String dir : path.split(":")) {
                File file = new File(dir, parts[0]);
                if (file.exists() && file.canExecute()) {
                    try {
                        ProcessBuilder pb = new ProcessBuilder(parts);
                        pb.directory(currentDirectory);

                        if (redirect) {
                            if (appendStdout) pb.redirectOutput(ProcessBuilder.Redirect.appendTo(getOutputFile(currentDirectory, redirectFile)));
                            else pb.redirectOutput(getOutputFile(currentDirectory, redirectFile));
                        } else {
                            pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
                        }

                        if (redirectErr) {
                            if (appendStderr) pb.redirectError(ProcessBuilder.Redirect.appendTo(getOutputFile(currentDirectory, stderrFile)));
                            else pb.redirectError(getOutputFile(currentDirectory, stderrFile));
                        } else {
                            pb.redirectError(ProcessBuilder.Redirect.INHERIT);
                        }

                        Process process = pb.start();

                        if (background) {
                            int jobId = nextJobId++;
                            jobs.put(jobId, process);
                            jobNames.put(jobId, String.join(" ", parts));
                            System.out.println("[" + jobId + "] " + process.pid());
                        } else {
                            process.waitFor();
                        }

                        found = true;
                    } catch (Exception e) { e.printStackTrace(); }
                    break;
                }
            }

            if (!found) System.out.println(input + ": command not found");
        }

        scanner.close();
    }
}