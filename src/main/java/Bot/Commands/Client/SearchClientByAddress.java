package Bot.Commands.Client;

import Domain.Client;
import Services.ClientService;

public class SearchClientByAddress extends AbstractSearchClientCommand {
    public SearchClientByAddress(ClientService clientService) {
        super(clientService);
    }

    @Override public String command() { return "/search_address"; }
    @Override public String description() { return "найти клиента по адресу"; }
    @Override protected String fieldName() { return "адрес"; }
    @Override protected String commandArgument() { return "Ленина"; }
    @Override protected String value(Client client) { return client.getAddress(); }
}
