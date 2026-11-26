package learner.util;

import net.automatalib.alphabet.Alphabet;
import net.automatalib.automaton.transducer.MealyMachine;
import net.automatalib.serialization.dot.GraphDOT;
import net.automatalib.visualization.dot.DOT;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.PrintWriter;

public class Util {

    // ************************//
    // Some auxiliary methods //
    // ************************//
    /**
     * Produces a dot-file and a PDF (if graphviz is installed)
     *
     * @param fileName     filename without extension - will be used for the .dot
     *                     and .pdf
     * @param model
     * @param alphabet
     * @param verboseError whether to print an error explaing that you need graphviz
     * @throws FileNotFoundException
     * @throws IOException
     */
    public static void produceOutput(String fileName, MealyMachine<?, String, ?, String> model,
                                     Alphabet<String> alphabet, boolean verboseError) throws FileNotFoundException, IOException {
        PrintWriter dotWriter = new PrintWriter(fileName + ".dot");
        GraphDOT.write(model, alphabet, dotWriter);
        try {
            File file = new File(fileName + ".dot");
            DOT.runDOT(file, "pdf", new File(fileName + ".pdf"));
            System.out.println("result written to " + file.getAbsolutePath());
        } catch (Exception e) {
            if (verboseError) {
                System.err.println("Warning: Install graphviz to convert dot-files to PDF");
                System.err.println(e.getMessage());
            }
        }
        dotWriter.close();
    }
}
