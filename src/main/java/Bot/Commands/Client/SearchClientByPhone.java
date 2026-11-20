package Bot.Commands.Client;

import Domain.Client;
import Services.ClientService;

public class SearchClientByPhone extends AbstractSearchClientCommand {
    public SearchClientByPhone(ClientService clientService) {
        super(clientService);
    }

    @Override public String command() { return "/search_phone"; }
    @Override public String description() { return "найти клиента по телефону"; }
    @Override protected String fieldName() { return "номер телефона"; }
    @Override protected String commandArgument() { return "+79990000001"; }
    @Override protected String value(Client client) { return client.getPhone(); }
}
