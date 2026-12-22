package ma.ebank.mcp.tools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Service
public class EbankMcpTools {

    private final RestClient restClient;

    public EbankMcpTools(RestClient backendRestClient) {
        this.restClient = backendRestClient;
    }

    @Tool(description = "Lister tous les clients de la banque")
    public List<?> listCustomers() {
        return restClient.get().uri("/customers").retrieve().body(List.class);
    }

    @Tool(description = "Consulter un client par son identifiant")
    public Object getCustomerById(@ToolParam(description = "Identifiant du client") Long id) {
        return restClient.get().uri("/customers/{id}", id).retrieve().body(Object.class);
    }

    @Tool(description = "Lister tous les comptes bancaires avec les informations du client")
    public List<?> listAccounts() {
        return restClient.get().uri("/accounts").retrieve().body(List.class);
    }

    @Tool(description = "Consulter un compte bancaire par son identifiant")
    public Object getAccountById(@ToolParam(description = "Identifiant du compte (UUID)") String id) {
        return restClient.get().uri("/accounts/{id}", id).retrieve().body(Object.class);
    }

    @Tool(description = "Lister les comptes bancaires d'un client donné")
    public List<?> getAccountsByCustomer(@ToolParam(description = "Identifiant du client") Long customerId) {
        return restClient.get().uri("/accounts/customer/{customerId}", customerId).retrieve().body(List.class);
    }

    @Tool(description = "Créer un nouveau compte bancaire pour un client")
    public Object createAccount(
            @ToolParam(description = "Identifiant du client propriétaire") Long customerId,
            @ToolParam(description = "Solde initial du compte") double balance,
            @ToolParam(description = "Devise (ex: MAD, EUR, USD)") String currency,
            @ToolParam(description = "Type de compte: CURRENT_ACCOUNT ou SAVING_ACCOUNT") String type) {
        Map<String, Object> body = Map.of(
                "customerId", customerId,
                "balance", balance,
                "currency", currency,
                "type", type
        );
        return restClient.post().uri("/accounts").body(body).retrieve().body(Object.class);
    }
}
