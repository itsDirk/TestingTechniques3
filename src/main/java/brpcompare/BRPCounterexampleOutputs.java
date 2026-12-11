package brpcompare;

import net.automatalib.automaton.transducer.impl.CompactMealy;
import net.automatalib.word.Word;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;

public class BRPCounterexampleOutputs {

    private static final String COMPARISON_FILE = "results/Comparisons/brp_comparisons.txt";
    private static final String RESULTS_DIRECTORY = "results";

    public static void main(String[] args) throws IOException {
        Path comparisonFile = Paths.get(COMPARISON_FILE);
        if (!Files.isRegularFile(comparisonFile)) {
            throw new IOException("Comparison results file does not exist: " + comparisonFile);
        }

        List<String> lines = Files.readAllLines(comparisonFile, StandardCharsets.UTF_8);
        Path implementationModel = null;
        Path referenceModel = null;
        boolean awaitingCounterexample = false;
        int replayCount = 0;

        for (String line : lines) {
            if (line.startsWith("Comparing ")) {
                String comparison = line.substring("Comparing ".length());
                int separator = comparison.indexOf(" with ");
                if (separator < 0) {
                    throw new IOException("Invalid comparison entry: " + line);
                }

                implementationModel = Paths.get(RESULTS_DIRECTORY)
                        .resolve(comparison.substring(0, separator).trim());
                referenceModel = Paths.get(RESULTS_DIRECTORY)
                        .resolve(comparison.substring(separator + " with ".length()).trim());
                awaitingCounterexample = false;
            } else if (line.equals("The automata are not equal!")) {
                awaitingCounterexample = true;
            } else if (line.startsWith("Counterexample: ")) {
                if (!awaitingCounterexample || implementationModel == null || referenceModel == null) {
                    throw new IOException("Counterexample has no matching comparison entry: " + line);
                }

                String counterexample = line.substring("Counterexample: ".length()).trim();
                if (counterexample.isEmpty()) {
                    throw new IOException("Counterexample input is empty.");
                }

                replay(referenceModel, implementationModel, counterexample);
                replayCount++;
                awaitingCounterexample = false;
            } else if (line.equals("The automata are equal!")) {
                awaitingCounterexample = false;
            }
        }

        System.out.println("Replayed " + replayCount + " recorded counterexample(s).");
    }

    private static void replay(Path referenceModelPath, Path implementationModelPath,
                               String counterexample) throws IOException {
        GraphvizParser referenceParser = new GraphvizParser(referenceModelPath);
        GraphvizParser implementationParser = new GraphvizParser(implementationModelPath);
        CompactMealy<String, String> referenceMachine = referenceParser.createMachine();
        CompactMealy<String, String> implementationMachine = implementationParser.createMachine();
        Word<String> input = Word.fromList(Arrays.asList(counterexample.split("\\s+")));

        System.out.println("\n" + implementationModelPath);
        System.out.println("Counterexample: " + counterexample);
        System.out.println("Expected output (reference): " + referenceMachine.computeOutput(input));
        System.out.println("Found output (implementation): " + implementationMachine.computeOutput(input));
    }
}
