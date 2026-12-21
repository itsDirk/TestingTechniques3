package experiment.example;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.learnlib.exception.SULException;
import de.learnlib.sul.SUL;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * SUL for checking whether an invited user can knock on an invite-only room.
 * Configure SYNAPSE_BASE_URL, SYNAPSE_SERVER_NAME, and
 * SYNAPSE_ADMIN_ACCESS_TOKEN in the environment.
 */
public class SynapseKnockingSUL implements SUL<String, String> {
    private static final String MEMBERSHIP_INPUT = "roomMembership_user-1_room-1";
    private static final String KNOCK_INPUT = "knockRoom_user-1_room-1";

    private final String baseUrl;
    private final String serverName;
    private final String adminToken;
    private final String userId;
    private final String userLocalpart;
    private final String userPassword = UUID.randomUUID().toString();
    private String userToken;
    private String roomId;

    public SynapseKnockingSUL() {
        this.baseUrl = requiredEnvironment("SYNAPSE_BASE_URL").replaceAll("/+$", "");
        this.serverName = requiredEnvironment("SYNAPSE_SERVER_NAME");
        this.adminToken = requiredEnvironment("SYNAPSE_ADMIN_ACCESS_TOKEN");

        this.userLocalpart = "bbc-user1-" + UUID.randomUUID().toString().replace("-", "");
        this.userId = "@" + userLocalpart + ":" + serverName;

        try {
            createUser();
            loginUser();
        } catch (Exception e) {
            throw new SULException(e);
        }
    }

    @Override
    public void pre() {
        try {
            prepareInvitedRoom();
        } catch (Exception e) {
            throw new SULException(e);
        }
    }

    @Override
    public void post() {
        // Keep the room so the next session can restore the invite without creating more rooms.
    }

    @Override
    public String step(String input) throws SULException {
        if (roomId == null) {
            throw new SULException(new IllegalStateException("SUL session has not been initialized"));
        }

        try {
            if (MEMBERSHIP_INPUT.equals(input)) {
                return getMembership();
            }
            if (KNOCK_INPUT.equals(input)) {
                return knockRoom();
            }
            throw new IllegalArgumentException("Unsupported input: " + input);
        } catch (Exception e) {
            throw new SULException(e);
        }
    }

    private void createUser() throws IOException {
        JsonObject request = new JsonObject();
        request.addProperty("password", userPassword);
        request.addProperty("admin", false);
        request.addProperty("displayname", "BBC user 1");

        Response response = request("PUT",
                "/_synapse/admin/v2/users/" + pathSegment(userId), adminToken, request);
        requireSuccess("Create test user", response);
    }

    private void loginUser() throws IOException {
        JsonObject identifier = new JsonObject();
        identifier.addProperty("type", "m.id.user");
        identifier.addProperty("user", userLocalpart);

        JsonObject requestBody = new JsonObject();
        requestBody.addProperty("type", "m.login.password");
        requestBody.add("identifier", identifier);
        requestBody.addProperty("password", userPassword);

        Response response = request("POST", "/_matrix/client/v3/login", null, requestBody);
        requireSuccess("Log in test user", response);
        userToken = JsonParser.parseString(response.body).getAsJsonObject()
                .get("access_token").getAsString();
    }

    private void prepareInvitedRoom() throws IOException {
        if (roomId == null) {
            JsonObject createRoomRequest = new JsonObject();
            createRoomRequest.addProperty("preset", "private_chat");

            Response createResponse = request("POST", "/_matrix/client/v3/createRoom",
                    adminToken, createRoomRequest);
            requireSuccess("Create invite-only room", createResponse);
            roomId = JsonParser.parseString(createResponse.body).getAsJsonObject()
                    .get("room_id").getAsString();
        }

        JsonObject inviteRequest = new JsonObject();
        inviteRequest.addProperty("user_id", userId);
        Response inviteResponse = request("POST",
                "/_matrix/client/v3/rooms/" + pathSegment(roomId) + "/invite",
                adminToken, inviteRequest);
        requireSuccess("Invite test user", inviteResponse);
    }

    private String getMembership() throws IOException {
        String path = "/_synapse/admin/v1/rooms/" + pathSegment(roomId)
                + "/state?type=m.room.member";
        Response response = request("GET", path, adminToken, null);
        requireSuccess("Get room membership state", response);

        JsonArray events = JsonParser.parseString(response.body).getAsJsonObject()
                .getAsJsonArray("state");
        for (int i = 0; i < events.size(); i++) {
            JsonObject event = events.get(i).getAsJsonObject();
            if (userId.equals(event.get("state_key").getAsString())) {
                return event.getAsJsonObject("content").get("membership").getAsString();
            }
        }
        return "none";
    }

    private String knockRoom() throws IOException {
        Response response = request("POST",
                "/_matrix/client/v3/knock/" + pathSegment(roomId),
                userToken, new JsonObject());
        return Integer.toString(response.status);
    }

    private Response request(String method, String path, String accessToken, JsonObject body)
            throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(baseUrl + path).openConnection();
        connection.setRequestMethod(method);
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(15000);
        connection.setRequestProperty("Accept", "application/json");
        if (accessToken != null) {
            connection.setRequestProperty("Authorization", "Bearer " + accessToken);
        }
        if (body != null) {
            byte[] requestBytes = body.toString().getBytes(StandardCharsets.UTF_8);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            try (OutputStream output = connection.getOutputStream()) {
                output.write(requestBytes);
            }
        }

        try {
            int status = connection.getResponseCode();
            InputStream responseStream = status >= 400
                    ? connection.getErrorStream() : connection.getInputStream();
            String responseBody = responseStream == null ? "" : readFully(responseStream);
            return new Response(status, responseBody);
        } finally {
            connection.disconnect();
        }
    }

    private static String readFully(InputStream input) throws IOException {
        try (InputStream stream = input; ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int count;
            while ((count = stream.read(buffer)) != -1) {
                output.write(buffer, 0, count);
            }
            return new String(output.toByteArray(), StandardCharsets.UTF_8);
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

    private static String requiredEnvironment(String name) {
        String value = System.getenv(name);
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalStateException("Missing required environment variable " + name);
        }
        return value.trim();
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
