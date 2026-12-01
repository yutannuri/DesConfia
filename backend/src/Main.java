
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class Main {

    // Porta do nosso servidor.
    // Pense nela como a entrada pela qual o navegador conversa com o Java.
    private static final int PORT = 8080;

    // Endereço do banco SQLite.
    // Nosso armazém precisa estar no lugar certo para o Java encontrá-lo.
    private static final String DATABASE_URL = "jdbc:sqlite:database/desconfia.db";

    public static void main(String[] args) throws Exception {

        // Primeiro carregamos o driver do SQLite.
        Class.forName("org.sqlite.JDBC");

        // Garantimos que o banco e suas tabelas existam.
        initializeDatabase();

        // Criamos o servidor HTTP.
        HttpServer server = HttpServer.create(
            new InetSocketAddress(PORT), 0
        );

        // Criamos a rota responsável pela análise das mensagens.
        server.createContext("/api/analisar", exchange -> {

            if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
                sendResponse(exchange, 405, "{\"erro\":\"Método não permitido.\"}");
                return;
            }

            try {
                String requestBody = new String(
                    exchange.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8
                );

                String message = extractMessage(requestBody);

                if (message.isBlank()) {
                    sendResponse(exchange, 400,
                        "{\"erro\":\"Digite uma mensagem para analisar.\"}");
                    return;
                }

                List<String> findings = analyzeMessage(message);

                // Registramos a análise no banco.
                saveAnalysis(message, findings.size());

                // Montamos a resposta que o JavaScript receberá.
                String response = buildJsonResponse(findings);

                sendResponse(exchange, 200, response);

            } catch (Exception error) {
                error.printStackTrace();

                sendResponse(exchange, 500,
                    "{\"erro\":\"Não foi possível realizar a análise.\"}");
            }
        });

        server.start();

        System.out.println("==================================");
        System.out.println(" DESCONFIA — SERVIDOR INICIADO");
        System.out.println(" http://localhost:" + PORT);
        System.out.println("==================================");
    }


    // ======================================================
    // INICIALIZAÇÃO DO BANCO
    // Se o armazém não existir, vamos construí-lo.
    // ======================================================

    
private static void initializeDatabase() throws Exception {

    try (Connection connection = DriverManager.getConnection(DATABASE_URL)) {

        connection.createStatement().execute("PRAGMA foreign_keys = ON");

        // Verificamos se o banco já possui as tabelas.
        boolean databaseInitialized;

        try (var statement = connection.createStatement();
             var result = statement.executeQuery(
                 "SELECT name FROM sqlite_master WHERE type='table' AND name='regras'"
             )) {

            databaseInitialized = result.next();
        }

        // Se as tabelas já existem, preservamos o banco e o histórico.
        if (databaseInitialized) {
            System.out.println("Banco de dados já inicializado.");
            return;
        }

        // Se ainda não existem, construímos o banco pela primeira vez.
        String sql = Files.readString(Path.of("database/desconfia.sql"));

        for (String command : sql.split(";")) {

            if (command.isBlank()) {
                continue;
            }

            try (var statement = connection.createStatement()) {
                statement.execute(command);
            }
        }

        System.out.println("Banco de dados inicializado com sucesso.");
    }
}


    // ======================================================
    // ANÁLISE DA MENSAGEM
    // Aqui o Java consulta as regras armazenadas no banco.
    // ======================================================

    private static List<String> analyzeMessage(String message)
            throws Exception {

        List<String> findings = new ArrayList<>();

        String sql = """
            SELECT nome, padrao, explicacao
            FROM regras
            WHERE ativa = 1
            """;

        try (Connection connection = DriverManager.getConnection(DATABASE_URL);
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {

                String ruleName = result.getString("nome");
                String patterns = result.getString("padrao");
                String explanation = result.getString("explicacao");

                for (String item : patterns.split("\\|")) {

                    if (Pattern.compile(
                            Pattern.quote(item.trim()),
                            Pattern.CASE_INSENSITIVE
                        ).matcher(message).find()) {

                        findings.add(
                            ruleName + " — " + explanation
                        );

                        break;
                    }
                }
            }
        }

        return findings;
    }


    // ======================================================
    // EXTRAÇÃO DA MENSAGEM
    // Recebemos JSON do navegador e extraímos o texto.
    // ======================================================

    private static String extractMessage(String json) {

        Pattern pattern = Pattern.compile(
            "\"message\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\""
        );

        var matcher = pattern.matcher(json);

        if (!matcher.find()) {
            return "";
        }

        return matcher.group(1)
            .replace("\\n", "\n")
            .replace("\\r", "\r")
            .replace("\\\"", "\"")
            .replace("\\\\", "\\");
    }


    // ======================================================
    // REGISTRO DAS ANÁLISES
    // Nosso histórico de movimentação do armazém.
    // ======================================================

    private static void saveAnalysis(
            String message,
            int alertCount
    ) throws Exception {

        String sql = """
            INSERT INTO analises
            (mensagem, quantidade_alertas, resultado)
            VALUES (?, ?, ?)
            """;

        try (Connection connection = DriverManager.getConnection(DATABASE_URL);
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, message);
            statement.setInt(2, alertCount);
            statement.setString(
                3,
                alertCount > 0 ? "Sinais de alerta identificados"
                               : "Nenhum padrão identificado"
            );

            statement.executeUpdate();
        }
    }


    // ======================================================
    // CONSTRUÇÃO DA RESPOSTA JSON
    // O navegador precisa receber os resultados organizados.
    // ======================================================

    private static String buildJsonResponse(List<String> findings) {

        StringBuilder json = new StringBuilder();

        json.append("{\"total\":")
            .append(findings.size())
            .append(",\"findings\":[");

        for (int i = 0; i < findings.size(); i++) {

            if (i > 0) {
                json.append(",");
            }

            json.append("\"")
                .append(escapeJson(findings.get(i)))
                .append("\"");
        }

        json.append("]}");

        return json.toString();
    }


    // Escapamos caracteres especiais para não quebrar o JSON.
    private static String escapeJson(String text) {

        return text
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t");
    }


    // ======================================================
    // RESPOSTA HTTP
    // Entregamos os dados ao navegador.
    // ======================================================

    private static void sendResponse(
            com.sun.net.httpserver.HttpExchange exchange,
            int status,
            String response
    ) throws IOException {

        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
            "Content-Type",
            "application/json; charset=UTF-8"
        );

        exchange.getResponseHeaders().set(
            "Access-Control-Allow-Origin",
            "http://localhost:5500"
        );

        exchange.sendResponseHeaders(status, bytes.length);

        try (OutputStream output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }
}
