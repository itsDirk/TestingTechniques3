package experiment.seleniumsul;

import learner.*;
import learner.experiment.ControlledExperiment;
import learner.factory.EquivalenceOracleFactory;
import learner.factory.LearningAlgorithmFactory;
import learner.monitoredsul.MonitoredSUL;
import com.google.common.collect.ImmutableSet;
import de.learnlib.algorithm.LearningAlgorithm;
import de.learnlib.oracle.EquivalenceOracle;
import de.learnlib.sul.SUL;
import net.automatalib.alphabet.Alphabet;
import net.automatalib.alphabet.impl.GrowingMapAlphabet;
import net.automatalib.automaton.transducer.MealyMachine;
import net.automatalib.word.Word;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
//import org.openqa.selenium.firefox.FirefoxDriver;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collection;

/**
 * Created by ramon on 13-12-16.
 */
//@SuppressWarnings("unused")
public class SeleniumChocolateBarMachineLearner {


    public static WebDriver setupWebDriver(){
        // get project path
        Path project_path=Paths.get(new File("").getAbsolutePath());
        // install chromedriver in the webdriver/ folder in your project
        String chromeDriverLocation = project_path.toString() + "/webdriver/chromedriver.exe";
        System.setProperty("webdriver.chrome.driver",chromeDriverLocation);
        WebDriver driver = new ChromeDriver();

        /*
        // for Firefox: geckodriver
        String geckoDriverLocation = "path/to/webdriver"; //path of the geckodriver-file
        System.setProperty("webdriver.gecko.driver", geckoDriverLocation);
        WebDriver driver = new FirefoxDriver();
        */

        return driver;
    }
    public static void main(String[] args)  {

        // create input alphabet
        Collection<String> inputs = ImmutableSet.of("5ct", "10ct", "mars", "snickers", "twix");
        Alphabet<String> inputAlphabet = new GrowingMapAlphabet<String>(inputs);

        // create SUL
        WebDriver driver=setupWebDriver(); // setup webdriver for selenium
        Path project_path=Paths.get(new File("").getAbsolutePath());
        String sulURI = "file://" + project_path.toString() + "/sul/chocolate_bar_machine/website.html";
        SUL<String, String> sul = new SeleniumSUL(sulURI, driver);

        // monitor the SUL for determinism and counting inputs and resets
        MonitoredSUL<String,String> monitoredSul=new MonitoredSUL<String,String>(sul);

        // uses learning factory class to create learner
        LearningAlgorithmFactory learnerFactory = new LearningAlgorithmFactory(inputAlphabet,monitoredSul);
        // choose a specify type of learning method
        learnerFactory.method=LearningMethod.LStar;

        // use equivalence factory class to create equivalence Oracle
        EquivalenceOracleFactory equivalenceOracleFactory = new EquivalenceOracleFactory(inputAlphabet,monitoredSul);
        // choose a specify type of equivalence oracle and tune some params in the factory for the chosen equivalence oracle
        equivalenceOracleFactory.method=EquivalenceMethod.UserQueries;


        try {
            // run ControlledExperiment for detailed statistics, runSimpleExperiment for just the result
            ControlledExperiment controlledExperiment = new ControlledExperiment(learnerFactory.create(),
                    equivalenceOracleFactory.create(), monitoredSul, inputAlphabet);
            controlledExperiment.saveAllHypotheses = true;
            controlledExperiment.run();
        } finally {
            // make sure driver closed
            driver.close();
        }
    }

}
