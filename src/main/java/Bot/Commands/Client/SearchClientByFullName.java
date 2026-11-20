package Bot.Commands.Client;

import Domain.Client;
import Services.ClientService;

public class SearchClientByFullName extends AbstractSearchClientCommand {
    public SearchClientByFullName(ClientService clientService) {
        super(clientService);
    }

    @Override public String command() { return "/search_name"; }
    @Override public String description() { return "найти клиента по ФИО"; }
    @Override protected String fieldName() { return "ФИО"; }
    @Override protected String commandArgument() { return "Иванов"; }
    @Override protected String value(Client client) { return client.getFullName(); }
}
