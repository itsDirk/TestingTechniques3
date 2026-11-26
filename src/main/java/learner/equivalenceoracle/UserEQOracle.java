package learner.equivalenceoracle;

import de.learnlib.sul.SUL;
import de.learnlib.oracle.EquivalenceOracle.MealyEquivalenceOracle;
import de.learnlib.query.DefaultQuery;
import net.automatalib.automaton.transducer.MealyMachine;
import net.automatalib.word.Word;

import java.util.*;

/**
 * Created by ramon on 12-12-16.
 */
public class UserEQOracle implements MealyEquivalenceOracle<String, String> {
    private final SUL<String,String> sul;

    public UserEQOracle(SUL<String,String> sul) {
        this.sul = sul;
    }

    public DefaultQuery<String, Word<String>> findCounterExample(MealyMachine<?, String, ?, String> hypothesis, Collection<? extends String> allowedInputs) {
        System.out.println("Enter space-separated input sequence to try as a counter-experiment.example, or 'stop' to stop learning");
        System.out.println("Allowed inputs: " + allowedInputs);
        Scanner userInputScanner = new Scanner(System.in);
        askCE:
        do {
            String userInput = userInputScanner.nextLine();
            if (userInput.equals("stop")) {
                return null;
            } else {
                String[] sutInputs = userInput.split("\\s");
                if (sutInputs.length != 0) {
                    Word<String> input = Word.fromArray(sutInputs, 0, sutInputs.length);
                    for (String symbol : input) {
                        if (!allowedInputs.contains(symbol)) {
                            System.out.println("Unknown input '" + symbol + "', try again");
                            continue askCE;
                        }
                    }
                    Word<String> hypOutput = hypothesis.computeOutput(input);
                    Word<String> sulOutput = sulOutput(input);
                    System.out.println("SUL output: " + sulOutput);
                    System.out.println("HYP output: " + hypOutput);
                    if (!hypOutput.equals(sulOutput)) {
                        List<String> emptyList=Collections.emptyList();
                        Word<String> prefix=Word.fromList(emptyList);
                        return new DefaultQuery<String, Word<String>>(prefix, input, sulOutput);
                    } else {
                        System.out.println("Query '" + userInput + "' is not a counterexample, try again");
                    }
                }
            }
        } while (true);
    }

    private Word<String> sulOutput(Word<String> inputs) {
        sul.pre();
        List<String> output = new ArrayList<String>();
        for (String input: inputs) {
            output.add(sul.step(input));
        }
        sul.post();
        return Word.fromList(output);
    }
}
