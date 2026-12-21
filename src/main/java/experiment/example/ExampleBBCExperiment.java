package experiment.example;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import com.google.common.collect.ImmutableSet;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import de.learnlib.exception.SULException;
import de.learnlib.query.DefaultQuery;
import de.learnlib.sul.SUL;
import learner.EquivalenceMethod;
import learner.LearningMethod;
import learner.experiment.ControlledBBCExperiment;
import learner.factory.EquivalenceOracleFactory;
import learner.factory.LearningAlgorithmFactory;
import learner.monitoredsul.MonitoredSUL;
import net.automatalib.alphabet.Alphabet;
import net.automatalib.alphabet.impl.GrowingMapAlphabet;
import net.automatalib.common.util.Pair;
import net.automatalib.word.Word;

public class ExampleBBCExperiment {

    /**
     * Example of how to call a learner in a simple way with this class. Learns the ExampleSUL.
     * @param args
     * @throws IOException
     */
    public static void main(String [] args) throws IOException {

        String baseUrl = System.getenv("SYNAPSE_BASE_URL").replaceAll("/+$", "");
        String serverName = System.getenv("SYNAPSE_SERVER_NAME");
        String adminToken = System.getenv("SYNAPSE_ADMIN_ACCESS_TOKEN");
        String userLocalpart = "bbc-user1-" + UUID.randomUUID().toString().replace("-", "");
        String userId = "@" + userLocalpart + ":" + serverName;
        String userPassword = UUID.randomUUID().toString();

        JsonObject createUserRequest = new JsonObject();
        createUserRequest.addProperty("password", userPassword);
        createUserRequest.addProperty("admin", false);
        createUserRequest.addProperty("displayname", "BBC user 1");
        Response createUserResponse = request(baseUrl, "PUT",
                "/_synapse/admin/v2/users/" + pathSegment(userId), adminToken, createUserRequest);
        requireSuccess("Create test user", createUserResponse);

        JsonObject identifier = new JsonObject();
        identifier.addProperty("type", "m.id.user");
        identifier.addProperty("user", userLocalpart);
        JsonObject loginRequest = new JsonObject();
        loginRequest.addProperty("type", "m.login.password");
        loginRequest.add("identifier", identifier);
        loginRequest.addProperty("password", userPassword);
        Response loginResponse = request(baseUrl, "POST", "/_matrix/client/v3/login", null, loginRequest);
        requireSuccess("Log in test user", loginResponse);
        String userToken = JsonParser.parseString(loginResponse.body).getAsJsonObject()
                .get("access_token").getAsString();

        Collection<String> inputs = ImmutableSet.of(
                "roomMembership_user-1_room-1",
                "knockRoom_user-1_room-1");
        Alphabet<String> inputAlphabet = new GrowingMapAlphabet<>(inputs);

        // create safety properties encoded as Linear Temporal Logic (LTL) formulas
        Map<String, String> propertyLTLStrings = new HashMap<>();
        propertyLTLStrings.put("Invited users can knock",
                "[]((input==\"roomMembership_user-1_room-1\" && output==\"invite\") "
                        + "-> X(input==\"knockRoom_user-1_room-1\" -> output==\"200\"))");

        // define the callback for when a property counterexample is confirmed against the SUL
        Consumer<Pair<String, DefaultQuery<String, Word<String>>>> propertyViolationCallback = (labelCexPair) -> {
            String label = labelCexPair.getFirst();
            DefaultQuery<String, Word<String>> cex = labelCexPair.getSecond();

            System.out.println("SUL violates property " + label);
            System.out.println("  counterexample: " + cex.getInput());
            System.out.println("         outputs: " + cex.getOutput());
        };

        SUL<String, String> sul = new SUL<String, String>() {
            private String roomId;

            @Override
            public void pre() {
                try {
                    if (roomId == null) {
                        JsonObject createRoomRequest = new JsonObject();
                        createRoomRequest.addProperty("preset", "private_chat");
                        Response createRoomResponse = request(baseUrl, "POST",
                                "/_matrix/client/v3/createRoom", adminToken, createRoomRequest);
                        requireSuccess("Create invite-only room", createRoomResponse);
                        roomId = JsonParser.parseString(createRoomResponse.body).getAsJsonObject()
                                .get("room_id").getAsString();
                    }

                    JsonObject inviteRequest = new JsonObject();
                    inviteRequest.addProperty("user_id", userId);
                    Response inviteResponse = request(baseUrl, "POST",
                            "/_matrix/client/v3/rooms/" + pathSegment(roomId) + "/invite",
                            adminToken, inviteRequest);
                    requireSuccess("Invite test user", inviteResponse);
                } catch (IOException e) {
                    throw new SULException(e);
                }
            }

            @Override
            public void post() {
            }

            @Override
            public String step(String input) throws SULException {
                try {
                    if ("roomMembership_user-1_room-1".equals(input)) {
                        String path = "/_synapse/admin/v1/rooms/" + pathSegment(roomId)
                                + "/state?type=m.room.member";
                        Response response = request(baseUrl, "GET", path, adminToken, null);
                        requireSuccess("Get room membership state", response);

                        JsonArray events = JsonParser.parseString(response.body).getAsJsonObject()
                                .getAsJsonArray("state");
                        for (int i = 0; i < events.size(); i++) {
                            JsonObject event = events.get(i).getAsJsonObject();
                            if (userId.equals(event.get("state_key").getAsString())) {
                                return event.getAsJsonObject("content")
                                        .get("membership").getAsString();
                            }
                        }
                        return "none";
                    }

                    if ("knockRoom_user-1_room-1".equals(input)) {
                        Response response = request(baseUrl, "POST",
                                "/_matrix/client/v3/knock/" + pathSegment(roomId),
                                userToken, new JsonObject());
                        return Integer.toString(response.status);
                    }

                    throw new IllegalArgumentException("Unsupported input: " + input);
                } catch (IOException e) {
                    throw new SULException(e);
                }
            }
        };

        // monitor the sul for determinism and counting inputs and resets
        MonitoredSUL<String,String> monitoredSul;
        monitoredSul = new MonitoredSUL<>(sul);

        // use learning factory class to create learner
        LearningAlgorithmFactory learnerFactory = new LearningAlgorithmFactory(inputAlphabet,monitoredSul);
        // choose a specify type of learning method
        learnerFactory.method=LearningMethod.LStar;

        // use equivalence factory class to create equivalence Oracle
        EquivalenceOracleFactory equivalenceOracleFactory = new EquivalenceOracleFactory(inputAlphabet,monitoredSul);
        // choose a specify type of equivalence oracle and tune some params in the factory for the chosen equivalence oracle
        equivalenceOracleFactory.method=EquivalenceMethod.RandomWalk;
        equivalenceOracleFactory.randomWalk_chanceOfResetting=0.2;
        //equivalenceOracleFactory.randomWalk_numberOfSymbols=1000;


        // run ControlledBBCExperiment for detailed statistics, runSimpleExperiment for just the result
        ControlledBBCExperiment controlledExperiment =new ControlledBBCExperiment(
                propertyLTLStrings,
                learnerFactory.create(), equivalenceOracleFactory.create(),
                propertyViolationCallback,
                monitoredSul, inputAlphabet);
        // tune experiment
        controlledExperiment.saveAllHypotheses = true;
        controlledExperiment.run();

        // // run SimpleBBCExperiment (no detailed statistics)
        // SimpleBBCExperiment simpleExperiment = new SimpleBBCExperiment(propertyLTLStrings, learnerFactory.create(), equivalenceOracleFactory.create(), propertyViolationCallback, monitoredSul, inputAlphabet);
        // simpleExperiment.run();
    }

    private static Response request(String baseUrl, String method, String path,
                                    String accessToken, JsonObject body) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(baseUrl + path).openConnection();
        connection.setRequestMethod(method);
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(15000);
        connection.setRequestProperty("Accept", "application/json");
        if (accessToken != null) {
            connection.setRequestProperty("Authorization", "Bearer " + accessToken);
        }
        if (body != null) {
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            try (OutputStream output = connection.getOutputStream()) {
                output.write(body.toString().getBytes(StandardCharsets.UTF_8));
            }
        }

        try {
            int status = connection.getResponseCode();
            InputStream responseStream = status >= 400
                    ? connection.getErrorStream() : connection.getInputStream();
            String responseBody = "";
            if (responseStream != null) {
                try (InputStream stream = responseStream;
                     ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                    byte[] buffer = new byte[4096];
                    int count;
                    while ((count = stream.read(buffer)) != -1) {
                        output.write(buffer, 0, count);
                    }
                    responseBody = new String(output.toByteArray(), StandardCharsets.UTF_8);
                }
            }
            return new Response(status, responseBody);
        } finally {
            connection.disconnect();
        }
    }

    private static void requireSuccess(String operation, Response response) throws IOException {
        if (response.status < 200 || response.status >= 300) {
            throw new IOException(operation + " failed with HTTP " + response.status
                    + ": " + response.body);
        }
    }

    private static String pathSegment(String value) throws IOException {
        return URLEncoder.encode(value, "UTF-8").replace("+", "%20");
    }

    private static final class Response {
        private final int status;
        private final String body;

        private Response(int status, String body) {
            this.status = status;
            this.body = body;
        }
    }
}
