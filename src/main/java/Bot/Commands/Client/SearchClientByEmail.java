package Bot.Commands.Client;

import Domain.Client;
import Services.ClientService;

public class SearchClientByEmail extends AbstractSearchClientCommand {
    public SearchClientByEmail(ClientService clientService) {
        super(clientService);
    }

    @Override public String command() { return "/search_email"; }
    @Override public String description() { return "найти клиента по email"; }
    @Override protected String fieldName() { return "email"; }
    @Override protected String commandArgument() { return "ivanov@example.com"; }
    @Override protected String value(Client client) { return client.getEmail(); }
}
