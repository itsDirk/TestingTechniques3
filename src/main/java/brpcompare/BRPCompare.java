package brpcompare;

import com.google.common.collect.ImmutableSet;
import net.automatalib.util.automaton.Automata;
import net.automatalib.word.Word;

import java.io.File;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.Collection;

/**
 * Created by petra on 14-12-16.
 */
public class BRPCompare {

public static void main(String[] args) {

    String[] folders = {
        "BRP_implementation1",
        "BRP_implementation2",
        "BRP_implementation3",
        "BRP_implementation4",
        "BRP_implementation5",
        "BRP_implementation6"
    };

    String[] models = {
        "hypothesis0.dot",
        "hypothesis1.dot",
        "hypothesis2.dot",
        "hypothesis3.dot",
        "learnedModel.dot"
    };

    String refFolder = "results/BRP_ref";

    for (String folder : folders) {
        System.out.println("\n========== " + folder + " ==========");

        for (String model : models) {

            String model1 = refFolder + "/" + model;
            String model2 = "results/" + folder + "/" + model;

            File refFile = new File(model1);
            File implementationFile = new File(model2);

            if (!refFile.isFile()) {
                System.out.println("Reference model does not exist: " + model);
                continue;
            }

            if (!implementationFile.isFile()) {
                System.out.println(folder + ": " + model + " does not exist. Skipping.");
                continue;
            }

            System.out.println("\nComparing " + folder + "/" + model +
                    " with BRP_ref/" + model);

            try {
                wrapper(args, model1, model2);
            } catch (Exception e) {
                System.out.println("Could not compare " + model + ": " +
                        e.getMessage());
            }
        }
    }
}
    public static void wrapper(String[] args, String model1, String model2)
        throws IOException {

    Collection<String> inputAlphabet = ImmutableSet.of(
        "IACK", "IREQ_0_0_0", "IREQ_0_0_1",
        "IREQ_0_1_0", "IREQ_0_1_1",
        "IREQ_1_0_0", "IREQ_1_0_1",
        "IREQ_1_1_0", "IREQ_1_1_1",
        "ISENDFRAME", "ITIMEOUT"
    );

    GraphvizParser p = new GraphvizParser(Paths.get(model1));
    GraphvizParser p2 = new GraphvizParser(Paths.get(model2));

    try {
        Word<String> compareResult = Automata.findSeparatingWord(
            p.createMachine(),
            p2.createMachine(),
            inputAlphabet
        );

        if (compareResult == null) {
            System.out.println("The automata are equal!");
        } else {
            System.out.println("The automata are not equal!");
            System.out.println("Counterexample: " + compareResult);
        }

    } catch (NullPointerException e) {
        System.err.println("Could not compare models. Check the input alphabet.");
    }

    }
}
