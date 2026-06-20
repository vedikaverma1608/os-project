import java.util.Scanner;
import java.io.File;

public class Main {

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);

        while (true) {

            System.out.print("$ ");
            System.out.flush();

            String input = scanner.nextLine();

            // exit
            if (input.equals("exit")) {
                break;
            }

            // echo
            if (input.startsWith("echo ")) {
                System.out.println(input.substring(5));
                continue;
            }

            // type
            if (input.startsWith("type ")) {

                String command = input.substring(5);

                // Built-in commands
                if (command.equals("echo")
                        || command.equals("exit")
                        || command.equals("type")) {

                    System.out.println(command + " is a shell builtin");
                    continue;
                }

                // Search PATH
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

            // Invalid command
            System.out.println(input + ": command not found");
        }

        scanner.close();
    }
}