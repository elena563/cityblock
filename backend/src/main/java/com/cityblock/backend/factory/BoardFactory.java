package com.cityblock.backend.factory;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Comparator;
import java.util.LinkedList;
import java.util.stream.Collectors;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.cityblock.backend.entity.Board;
import com.cityblock.backend.entity.Space;
import com.cityblock.backend.entity.Card;
import com.cityblock.backend.entity.Deck;
import com.cityblock.backend.entity.Utility;
import com.cityblock.backend.entity.Property;
import com.cityblock.backend.entity.Group;
import com.cityblock.backend.entity.MetroStation;
import com.cityblock.backend.entity.TaxSpace;
import com.cityblock.backend.entity.enums.CardEffect;
import com.cityblock.backend.entity.enums.EventType;
import com.cityblock.backend.entity.enums.SpaceType;
import static com.cityblock.backend.entity.enums.EventType.CHANCE;
import static com.cityblock.backend.entity.enums.EventType.TROUBLE;


@Component
public class BoardFactory {
    private static final String GROUP_NAME_FIELD = "groupName";
    private static final String BASE_RENT_FIELD = "baseRent";
    private static final String PRICE_FIELD = "price";
    private final ObjectMapper objectMapper = new ObjectMapper();

    public void initBoard(Board board) throws IOException {
        // groups
        InputStream groupsIs = getClass().getResourceAsStream("/groups-config.json");
        List<Group> groups = objectMapper.readValue(groupsIs, new TypeReference<List<Group>>() {});
        
        Map<String, Group> groupsByName = groups.stream()
            .collect(Collectors.toMap(Group::getName, g -> g));

        // spaces
        List<Space> spaces = new ArrayList<>();
        
        spaces.addAll(loadSpaces("/board-config.json", groupsByName));
        spaces.addAll(loadSpaces("/properties-config.json", groupsByName));
        spaces.addAll(loadSpaces("/stations-config.json", groupsByName));
        spaces.addAll(loadSpaces("/utilities-config.json", groupsByName));

        spaces.sort(Comparator.comparingInt(Space::getPosition));
        board.setSpaces(spaces);

        // cards
        board.setDecks(createDecks());
        
        board.setPieces(new ArrayList<>());
    }

    public List<Deck> createDecks() throws IOException {
        Deck chanceDeck = loadDeck(CHANCE);
        Deck troubleDeck = loadDeck(TROUBLE);
        return List.of(chanceDeck, troubleDeck);
    }

    private List<Space> loadSpaces(String resourcePath, Map<String, Group> groupsByName) throws IOException {
        InputStream is = getClass().getResourceAsStream(resourcePath);
        JsonNode nodes = objectMapper.readTree(is);
        if (nodes == null) {
            return new ArrayList<>();
        }
        
        List<Space> spaces = new ArrayList<>();
        for (JsonNode node : nodes) {
            SpaceType type = SpaceType.valueOf(node.get("spaceType").asText());
            int position = node.get("position").asInt();
            String name = node.get("name").asText();
            
            Space space = switch (type) {
                case PROPERTY -> {
                    Property prop = new Property();
                    prop.setPosition(position);
                    prop.setName(name);
                    prop.setType(SpaceType.PROPERTY);
                    prop.setGroup(groupsByName.get(node.get(GROUP_NAME_FIELD).asText()));
                    prop.setBaseRent(node.get(BASE_RENT_FIELD).asInt());
                    prop.setPrice(node.get(PRICE_FIELD).asInt());
                    yield prop;
                }
                case METRO_STATION -> {
                    MetroStation ms = new MetroStation();
                    ms.setPosition(position);
                    ms.setName(name);
                    ms.setType(SpaceType.METRO_STATION);
                    ms.setColor(node.get("color").asText());
                    ms.setGroup(groupsByName.get(node.get(GROUP_NAME_FIELD).asText()));
                    ms.setBaseRent(node.get(BASE_RENT_FIELD).asInt());
                    ms.setPrice(node.get(PRICE_FIELD).asInt());
                    yield ms;
                }
                case UTILITY -> {
                    Utility utility = new Utility();
                    utility.setPosition(position);
                    utility.setName(name);
                    utility.setType(SpaceType.UTILITY);
                    utility.setGroup(groupsByName.get(node.get(GROUP_NAME_FIELD).asText()));
                    utility.setBaseRent(node.get(BASE_RENT_FIELD).asInt());
                    utility.setPrice(node.get(PRICE_FIELD).asInt());
                    yield utility;
                }
                case TAX -> {
                    TaxSpace tax = new TaxSpace();
                    tax.setPosition(position);
                    tax.setName(name);
                    tax.setType(SpaceType.TAX);
                    tax.setTaxAmount(node.get("taxAmount").asInt());
                    yield tax;
                }
                default -> {
                    Space defaultSpace = new Space();
                    defaultSpace.setPosition(position);
                    defaultSpace.setName(name);
                    defaultSpace.setType(type);
                    yield defaultSpace;
                }
            };
            spaces.add(space);
        }
        return spaces;
    }

    private Deck loadDeck(EventType type) throws IOException {
        String path = switch (type) {
            case CHANCE -> "/chances-config.json";
            case TROUBLE -> "/troubles-config.json";
        };
        
        InputStream is = getClass().getResourceAsStream(path);
        JsonNode nodes = objectMapper.readTree(is);
        
        List<Card> cards = new ArrayList<>();
        for (JsonNode node : nodes) {
            Card card = new Card();
            card.setName(node.get("name").asText());
            card.setDescription(node.get("description").asText());
            card.setEffect(CardEffect.valueOf(node.get("effect").asText()));
            card.setAmount(node.has("amount") ? node.get("amount").asInt() : 0);
            cards.add(card);
        }
        
        Collections.shuffle(cards);
        
        Deck deck = new Deck();
        deck.setType(type);
        deck.setCards(new LinkedList<>(cards));
        return deck;
    }
}
