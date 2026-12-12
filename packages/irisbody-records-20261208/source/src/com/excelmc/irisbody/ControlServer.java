package com.excelmc.irisbody;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/** TCP server, 127.0.0.1 only, newline-delimited JSON request/response. */
public class ControlServer {
    private final int port;
    private final BodyCore core;

    public ControlServer(int port, BodyCore core) {
        this.port = port;
        this.core = core;
    }

    public void start() {
        Thread t = new Thread(this::acceptLoop, "irisbody-control-server");
        t.setDaemon(true);
        t.start();
    }

    private void acceptLoop() {
        try (ServerSocket server = new ServerSocket(port, 8, InetAddress.getByName("127.0.0.1"))) {
            while (true) {
                Socket s = server.accept();
                Thread h = new Thread(() -> handle(s), "irisbody-conn");
                h.setDaemon(true);
                h.start();
            }
        } catch (IOException e) {
            IrisBodyMod.LOGGER.error("[IrisBody] control server failed", e);
        }
    }

    private void handle(Socket s) {
        try (s;
             BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
             BufferedWriter out = new BufferedWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = in.readLine()) != null) {
                if (line.isBlank()) continue;
                String response;
                try {
                    Map<String, Object> req = Json.parseObject(line);
                    response = Json.write(core.dispatch(req));
                } catch (Exception e) {
                    response = Json.write(Json.map("ok", false, "error", "bad request: " + e.getMessage()));
                }
                out.write(response);
                out.write('\n');
                out.flush();
            }
        } catch (IOException ignored) {
            // controller went away; dead-man's switch handles any motion
        }
    }
}
