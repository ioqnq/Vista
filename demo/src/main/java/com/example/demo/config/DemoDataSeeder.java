
package com.example.demo.config;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.example.demo.domain.Property;
import com.example.demo.domain.PropertyImage;
import com.example.demo.domain.User;
import com.example.demo.repository.PropertyRepository;
import com.example.demo.repository.UserRepository;

@Configuration
@Profile("demo")
public class DemoDataSeeder {

    // Cele 5 conturi HOST
    private static final String[][] HOSTS = {
        {"Ana", "Demo", "ana@vista.test"},
        {"Maria", "Demo", "maria@vista.test"},
        {"Andrei", "Demo", "andrei@vista.test"},
        {"Ioana", "Demo", "ioana@vista.test"},
        {"Victor", "Demo", "victor@vista.test"}
    };

    // FORMAT:
    // host|nume|locatie|pret/noapte|capacitate|tip

    private static final String PROPERTIES = """
        1|Modern Apartment Bucharest|Bucharest, Romania|110|4|APARTMENT
        1|Mountain Cabin Brasov|Brasov, Romania|170|6|CABIN
        1|Old Town Home Sibiu|Sibiu, Romania|95|5|HOUSE
        1|Forest Villa Sinaia|Sinaia, Romania|240|8|VILLA
        1|Seaside Apartment Constanta|Constanta, Romania|125|4|APARTMENT
        1|Central Loft Cluj|Cluj-Napoca, Romania|105|3|APARTMENT

        2|City Loft Rome|Rome, Italy|145|3|APARTMENT
        2|Family Apartment Paris|Paris, France|210|5|APARTMENT
        2|Milan Design Studio|Milan, Italy|155|2|APARTMENT
        2|Florence Riverside Retreat|Florence, Italy|190|5|HOUSE
        2|Naples Boutique Suite|Naples, Italy|120|2|HOTEL_ROOM
        2|Amalfi Coast Villa|Amalfi, Italy|390|9|VILLA
        2|Venice Canal Hideaway|Venice, Italy|225|3|APARTMENT
        2|Turin Garden Home|Turin, Italy|135|5|HOUSE

        3|Vienna Historic Apartment|Vienna, Austria|175|4|APARTMENT
        3|Prague Old Town Loft|Prague, Czechia|130|3|APARTMENT
        3|Budapest Danube View|Budapest, Hungary|115|4|APARTMENT
        3|Berlin Creative Studio|Berlin, Germany|140|2|APARTMENT
        3|Munich City House|Munich, Germany|260|6|HOUSE
        3|Zurich Lake Residence|Zurich, Switzerland|420|8|VILLA
        3|Geneva Alpine Apartment|Geneva, Switzerland|280|4|APARTMENT
        3|Warsaw Modern Flat|Warsaw, Poland|95|3|APARTMENT
        3|Krakow Heritage Stay|Krakow, Poland|105|5|HOUSE
        3|Salzburg Mountain Cabin|Salzburg, Austria|200|6|CABIN

        4|Barcelona Gothic Terrace|Barcelona, Spain|180|4|APARTMENT
        4|Madrid Central Apartment|Madrid, Spain|145|4|APARTMENT
        4|Lisbon Sunny Flat|Lisbon, Portugal|130|3|APARTMENT
        4|Porto Riverside Loft|Porto, Portugal|120|3|APARTMENT
        4|Valencia Beach House|Valencia, Spain|195|6|HOUSE
        4|Seville Patio Villa|Seville, Spain|280|8|VILLA
        4|Malaga Seaside Studio|Malaga, Spain|115|2|APARTMENT
        4|Granada Hilltop Home|Granada, Spain|150|5|HOUSE
        4|Nice Riviera Suite|Nice, France|195|2|HOTEL_ROOM
        4|Cannes Modern Villa|Cannes, France|410|10|VILLA
        4|Bordeaux Wine Country House|Bordeaux, France|220|6|HOUSE
        4|Lyon Boutique Apartment|Lyon, France|140|4|APARTMENT

        5|London Garden Apartment|London, United Kingdom|240|4|APARTMENT
        5|Edinburgh Castle View|Edinburgh, United Kingdom|195|5|HOUSE
        5|Dublin Docklands Loft|Dublin, Ireland|185|3|APARTMENT
        5|Amsterdam Canal House|Amsterdam, Netherlands|270|6|HOUSE
        5|Rotterdam Harbor Apartment|Rotterdam, Netherlands|150|4|APARTMENT
        5|Copenhagen Nordic Studio|Copenhagen, Denmark|195|2|APARTMENT
        5|Stockholm Waterfront Suite|Stockholm, Sweden|230|2|HOTEL_ROOM
        5|Oslo Forest Cabin|Oslo, Norway|210|5|CABIN
        5|Helsinki Design Flat|Helsinki, Finland|165|4|APARTMENT
        5|Athens Acropolis Apartment|Athens, Greece|135|4|APARTMENT
        5|Santorini Sunset Villa|Santorini, Greece|440|8|VILLA
        5|Dubrovnik Old Town Stay|Dubrovnik, Croatia|200|4|APARTMENT
        5|Split Adriatic House|Split, Croatia|215|6|HOUSE
        5|Istanbul Bosphorus Loft|Istanbul, Turkey|175|3|APARTMENT
        """;

    @Bean
    CommandLineRunner seedDemoData(
            UserRepository userRepository,
            PropertyRepository propertyRepository,
            PasswordEncoder passwordEncoder) {

        return args -> {

            String password = System.getenv("VISTA_DEMO_PASSWORD");

            if (password == null || password.isBlank()) {
                throw new IllegalStateException(
                    "Set VISTA_DEMO_PASSWORD before starting the demo profile"
                );
            }

            // 1. Crearea utilizatorilor HOST
            for (String[] host : HOSTS) {

                String firstName = host[0];
                String lastName = host[1];
                String email = host[2];

                User existingUser =
                    userRepository.findByEmail(email).orElse(null);

                if (existingUser == null) {

                    User user = new User();

                    user.setFirstName(firstName);
                    user.setLastName(lastName);
                    user.setEmail(email);
                    user.setPassword(
                        passwordEncoder.encode(password)
                    );
                    user.setRole("HOST");

                    userRepository.save(user);

                } else if (!"HOST".equalsIgnoreCase(
                        existingUser.getRole())) {

                    throw new IllegalStateException(
                        "The account " + email +
                        " already exists but is not a HOST"
                    );
                }
            }

            // 2. Citim proprietatile deja existente
            // ca sa nu le duplicam la repornire.

            Map<String, Set<String>> existingNames =
                new HashMap<>();

            for (String[] host : HOSTS) {

                String email = host[2];

                Set<String> names = new HashSet<>();

                for (Property property :
                        propertyRepository.findByHostEmail(email)) {

                    names.add(
                        property.getName().toLowerCase(Locale.ROOT)
                    );
                }

                existingNames.put(email, names);
            }

            // 3. Crearea celor 50 de proprietati

            int index = 0;
            int inserted = 0;

            for (String line : PROPERTIES.lines().toList()) {

                line = line.trim();

                if (line.isEmpty()) {
                    continue;
                }

                String[] data = line.split("\\|", -1);

                if (data.length != 6) {
                    throw new IllegalStateException(
                        "Invalid property: " + line
                    );
                }

                index++;

                int hostIndex = Integer.parseInt(data[0]) - 1;

                if (hostIndex < 0 || hostIndex >= HOSTS.length) {
                    throw new IllegalStateException(
                        "Invalid host number"
                    );
                }

                String hostEmail = HOSTS[hostIndex][2];

                String name = data[1];
                String location = data[2];

                double price = Double.parseDouble(data[3]);
                int maxGuests = Integer.parseInt(data[4]);

                String propertyType = data[5];

                String nameKey = name.toLowerCase(Locale.ROOT);

                // Nu adaugam aceeasi proprietate de doua ori
                if (existingNames.get(hostEmail).contains(nameKey)) {
                    continue;
                }

                // Imagini demonstrative online, diferite pentru fiecare.
                String image1 =
                    "https://picsum.photos/seed/vista-" +
                    index + "-a/1200/800";

                String image2 =
                    "https://picsum.photos/seed/vista-" +
                    index + "-b/1200/800";

                Property property = new Property();

                property.setName(name);
                property.setLocation(location);
                property.setPricePerNight(price);
                property.setMaxGuests(maxGuests);
                property.setPropertyType(propertyType);

                // Asocierea cu contul HOST
                property.setHostEmail(hostEmail);

                property.setImageUrl(image1);

                // Rating demonstrativ, nu review real
                property.setRating(
                    4.0 + ((index * 7) % 10) / 10.0
                );

                property.setDescription(
                    "A comfortable " +
                    propertyType.toLowerCase().replace("_", " ") +
                    " located in " + location +
                    ". Suitable for up to " + maxGuests +
                    " guests, offering a relaxing stay " +
                    "and convenient access to local attractions."
                );

                // Facilitati diferite pentru testarea filtrelor
                property.setBreakfastIncluded(
                    propertyType.equals("HOTEL_ROOM")
                    || index % 5 == 0
                );

                property.setAllowsPets(index % 3 == 0);
                property.setParkingSpace(index % 2 == 0);
                property.setSmokingArea(index % 11 == 0);

                property.setRestaurant(
                    propertyType.equals("HOTEL_ROOM")
                    || index % 7 == 0
                );

                property.setFrontDesk(
                    propertyType.equals("HOTEL_ROOM")
                );

                // Asocierea imaginilor cu proprietatea
                property.addImage(
                    new PropertyImage(image1, property)
                );

                property.addImage(
                    new PropertyImage(image2, property)
                );

                propertyRepository.save(property);

                existingNames.get(hostEmail).add(nameKey);
                inserted++;
            }

            if (index != 50) {
                throw new IllegalStateException(
                    "Expected 50 properties, found " + index
                );
            }

            System.out.println(
                "Vista: " + inserted +
                " new demo properties added. " +
                (index - inserted) +
                " demo properties already existed."
            );
        };
    }
}
