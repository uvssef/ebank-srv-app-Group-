package org.example.ebankbot.agents;

import org.springframework.ai.tool.annotation.Tool;

import java.util.List;
import java.util.Map;

// Seuls outils donnes au LLM quand un client parle. Ils n'ont aucun parametre :
// le LLM ne peut donc pas demander les donnees d'un autre client.
public class ClientTools {
    private final BankMcpClient bank;
    private final long customerId;

    public ClientTools(BankMcpClient bank, long customerId) {
        this.bank = bank;
        this.customerId = customerId;
    }

    @Tool(description = "Get the profile (id, name, email) of the connected customer")
    public Map<String, Object> monProfil() {
        return bank.client(customerId);
    }

    @Tool(description = "Get the bank accounts (id, createdAt, type, balance) of the connected customer")
    public List<Map<String, Object>> mesComptes() {
        return bank.comptes(customerId);
    }
}
