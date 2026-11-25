package org.codemetrics.cli;

import java.io.PrintStream;
import java.util.Optional;

public class Main {
    public static void main(String[] args) {
        System.exit(run(args, System.out));
    }

    public static int run(String[] args, PrintStream output) {
        CliRunner runner = new CliRunner(path -> {
            output.println("Analysis service is not connected");
            return new CliResult(
                    Optional.empty(),
                    ExitCode.INCOMPLETE_ANALYSIS);
        }, output);

        int code = runner.run(args);

        if (code == ExitCode.INVALID_CONFIGURATION.getCode()) {
            output.println("Invalid or missing project path.");
        }
        return code;
    }
}
