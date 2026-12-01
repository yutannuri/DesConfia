
/* ==========================================================
   DESCONFIA — MOTOR DE ANÁLISE
   O JavaScript conversa com o backend Java.
   O Java consulta as regras armazenadas no SQLite.
   ========================================================== */

// 1. CAPTURANDO OS ELEMENTOS DO HTML

const messageInput = document.getElementById("message-input");
const analyzeButton = document.getElementById("analyze-button");
const characterCount = document.getElementById("character-count");
const analysisResult = document.getElementById("analysis-result");

// Endereço da nossa API Java.
const API_URL = "http://localhost:8080/api/analisar";

if (!messageInput || !analyzeButton || !characterCount || !analysisResult) {

    console.error("Erro: não foi possível encontrar todos os elementos do analisador.");

} else {

    // 2. CONTADOR DE CARACTERES

    messageInput.addEventListener("input", () => {

        const totalCharacters = messageInput.value.length;

        characterCount.textContent = `${totalCharacters} / 5000 caracteres`;

    });


    // 3. EXIBIÇÃO DO RESULTADO

    function displayResult(data) {

        analysisResult.replaceChildren();
        analysisResult.classList.add("active");

        const title = document.createElement("h3");
        const description = document.createElement("p");
        const findingsContainer = document.createElement("div");

        const findings = data.findings || [];

        // Nenhum padrão identificado.
        if (findings.length === 0) {

            title.textContent = "Nenhum sinal previsto nas regras foi identificado.";

            description.textContent =
                "Isso não significa que a mensagem seja segura. A análise é limitada às regras cadastradas.";

        } else {

            title.textContent =
                `${data.total} possível(is) sinal(is) de alerta identificado(s).`;

            description.textContent =
                "Confira os indicadores encontrados e avalie o contexto da mensagem.";

            findings.forEach(finding => {

                const item = document.createElement("div");
                const itemTitle = document.createElement("h4");
                const itemDescription = document.createElement("p");

                item.classList.add("finding-item");

                // O Java devolve cada alerta como uma string.
                // Separamos o nome da explicação.
                const parts = finding.split(" — ");

                itemTitle.textContent = parts[0] || finding;
                itemDescription.textContent = parts.slice(1).join(" — ");

                item.append(itemTitle, itemDescription);

                findingsContainer.appendChild(item);

            });

        }

        // 4. RECOMENDAÇÕES DE SEGURANÇA

        const recommendationTitle = document.createElement("h4");

        recommendationTitle.textContent = "Recomendações de segurança";

        const recommendationList = document.createElement("ul");

        const recommendations = [
            "Não clique em links desconhecidos.",
            "Não forneça senhas ou códigos de autenticação.",
            "Confirme a identidade do remetente por um canal oficial.",
            "Não realize pagamentos sob pressão."
        ];

        recommendations.forEach(recommendation => {

            const item = document.createElement("li");

            item.textContent = recommendation;

            recommendationList.appendChild(item);

        });

        analysisResult.append(
            title,
            description,
            findingsContainer,
            recommendationTitle,
            recommendationList
        );

        const relatedContentLink = document.createElement("a");
        relatedContentLink.href = "#conteudos";
        relatedContentLink.className = "result-related-link";
        relatedContentLink.textContent = "Acessar conteúdos relacionados →";
        analysisResult.appendChild(relatedContentLink);

    }


    // 5. COMUNICAÇÃO COM O BACKEND JAVA

    async function analyzeMessage(message) {

        analyzeButton.disabled = true;
        analyzeButton.textContent = "Analisando...";

        analysisResult.replaceChildren();

        const loadingMessage = document.createElement("p");

        loadingMessage.textContent = "Analisando a mensagem. Aguarde...";

        analysisResult.appendChild(loadingMessage);
        analysisResult.classList.add("active");

        try {

            const response = await fetch(API_URL, {

                method: "POST",

                // text/plain evita uma requisição OPTIONS
                // de preflight no navegador.
                // O conteúdo continua sendo JSON.
                headers: {
                    "Content-Type": "text/plain;charset=UTF-8"
                },

                body: JSON.stringify({
                    message: message
                })

            });

            const data = await response.json();

            if (!response.ok) {

                throw new Error(
                    data.erro || "Não foi possível analisar a mensagem."
                );

            }

            // O resultado veio do Java e do banco SQLite.
            displayResult(data);

        } catch (error) {

            console.error("Erro na comunicação com o backend:", error);

            analysisResult.replaceChildren();

            const errorMessage = document.createElement("p");

            errorMessage.textContent =
                "Não foi possível conectar ao servidor. Verifique se o backend Java está em execução.";

            analysisResult.appendChild(errorMessage);
            analysisResult.classList.add("active");

        } finally {

            analyzeButton.disabled = false;
            analyzeButton.textContent = "Analisar mensagem";

        }

    }


    // 6. EVENTO DO BOTÃO DE ANÁLISE

    analyzeButton.addEventListener("click", () => {

        const message = messageInput.value.trim();

        if (message.length === 0) {

            analysisResult.replaceChildren();

            const warning = document.createElement("p");

            warning.textContent =
                "Digite ou cole uma mensagem antes de iniciar a análise.";

            analysisResult.appendChild(warning);
            analysisResult.classList.add("active");

            messageInput.focus();

            return;

        }

        if (message.length > 5000) {

            analysisResult.replaceChildren();

            const warning = document.createElement("p");

            warning.textContent =
                "A mensagem ultrapassou o limite de 5000 caracteres.";

            analysisResult.appendChild(warning);
            analysisResult.classList.add("active");

            return;

        }

        analyzeMessage(message);

    });

}


// Fim do arquivo.
// Agora quem analisa é o Java. O JavaScript apresenta o resultado.
