package com.afrifootball.datafoundation.mockdata.generator;

import java.util.List;
import java.util.Map;

/**
 * Curated pools of common given/family names, grouped by the country whose onomastics
 * they're drawn from.
 *
 * <p><b>These are generic, commonly-occurring names - not the identities of real
 * footballers.</b> The generator combines first and last names from these pools
 * essentially at random, so any resemblance a generated full name bears to a real
 * person, living or dead, professional footballer or not, is coincidental. No real
 * career statistics, club history or honours are ever attached to a generated name.
 */
final class NamePools {

    private NamePools() {
    }

    static final Map<String, List<String>> FIRST_NAMES = Map.ofEntries(
            Map.entry("NGA", List.of("Chinedu", "Emeka", "Uche", "Ifeanyi", "Oluwaseun", "Adebayo", "Tunde", "Segun",
                    "Chukwuemeka", "Abubakar", "Musa", "Ibrahim", "Yusuf", "Kelechi", "Chijioke", "Obinna", "Femi",
                    "Wale", "Danladi", "Suleiman")),
            Map.entry("SEN", List.of("Mamadou", "Ousmane", "Ibrahima", "Moussa", "Cheikh", "Abdoulaye", "Pape",
                    "Alioune", "Modou", "Serigne", "Babacar", "Demba", "Lamine", "El Hadji", "Souleymane", "Amadou",
                    "Khadim", "Issa", "Boubacar", "Ismaila")),
            Map.entry("GHA", List.of("Kwame", "Kofi", "Kwabena", "Yaw", "Kwesi", "Kojo", "Nana", "Emmanuel", "Samuel",
                    "Daniel", "Isaac", "Richmond", "Mohammed", "Abdul", "Kelvin", "Fatawu", "Ernest", "Joseph",
                    "Gideon", "Benjamin")),
            Map.entry("CIV", List.of("Yao", "Kouassi", "Koffi", "Aya", "Didier", "Serge", "Franck", "Ibrahim",
                    "Souleymane", "Mamadou", "Lacina", "Wilfried", "Max", "Eric", "Jean-Marc", "Patrick", "Ousmane",
                    "Abdoul", "Cedric", "Gervais")),
            Map.entry("MAR", List.of("Youssef", "Mohamed", "Hamza", "Achraf", "Nabil", "Karim", "Abdelkarim",
                    "Soufiane", "Khalid", "Ayoub", "Mehdi", "Adil", "Rachid", "Walid", "Anas", "Zakaria", "Imad",
                    "Yassine", "Othmane", "Oussama")),
            Map.entry("EGY", List.of("Mohamed", "Ahmed", "Mahmoud", "Ibrahim", "Hossam", "Amr", "Omar", "Karim",
                    "Tarek", "Hany", "Sherif", "Khaled", "Mostafa", "Walid", "Ayman", "Sameh", "Tamer", "Islam",
                    "Hesham", "Ziad")),
            Map.entry("DZA", List.of("Riyad", "Islam", "Youcef", "Sofiane", "Rachid", "Nabil", "Ramy", "Zinedine",
                    "Karim", "Adem", "Oussama", "Mehdi", "Bilal", "Farouk", "Amine", "Yacine", "Hichem", "Abdelkader",
                    "Walid", "Fouad")),
            Map.entry("TUN", List.of("Wahbi", "Youssef", "Hamza", "Ferjani", "Ellyes", "Naim", "Yassine", "Anice",
                    "Bassem", "Ghailene", "Mohamed", "Issam", "Seifeddine", "Dylan", "Ali", "Taha", "Montassar",
                    "Firas", "Saber", "Saif")),
            Map.entry("CMR", List.of("Samuel", "André", "Vincent", "Joel", "Christian", "Clinton", "Karl", "Eric",
                    "Jean", "Andre-Frank", "Nicolas", "Collins", "Yannick", "Martin", "Francis", "Harold", "Nouhou",
                    "Pierre", "Olivier", "Bryan")),
            Map.entry("ZAF", List.of("Thabo", "Siphiwe", "Itumeleng", "Lucas", "Percy", "Bongani", "Hlompho",
                    "Themba", "Sibusiso", "Keagan", "Lebo", "Andile", "Mothobi", "Kamohelo", "Teboho", "Thembinkosi",
                    "Ronwen", "Dean", "Rushwin", "Njabulo"))
    );

    static final Map<String, List<String>> LAST_NAMES = Map.ofEntries(
            Map.entry("NGA", List.of("Okafor", "Eze", "Okonkwo", "Adeyemi", "Okoye", "Balogun", "Mustapha", "Aliyu",
                    "Nwosu", "Chukwu", "Yakubu", "Abiodun", "Igwe", "Ogundele", "Danjuma", "Obi", "Adebanjo", "Ike",
                    "Lawal", "Nwachukwu")),
            Map.entry("SEN", List.of("Diallo", "Ndiaye", "Diop", "Fall", "Sarr", "Gueye", "Mbaye", "Faye", "Cissé",
                    "Sow", "Diouf", "Seck", "Thiam", "Ba", "Dieng", "Sy", "Camara", "Toure", "Kane", "Diatta")),
            Map.entry("GHA", List.of("Mensah", "Owusu", "Asante", "Boateng", "Appiah", "Agyemang", "Opoku", "Adjei",
                    "Darko", "Yeboah", "Frimpong", "Acheampong", "Amponsah", "Osei", "Baffoe", "Annan", "Quaye",
                    "Tetteh", "Addo", "Gyasi")),
            Map.entry("CIV", List.of("Kone", "Traore", "Diaby", "Toure", "Bamba", "Gnamien", "Coulibaly", "Diomande",
                    "Ouattara", "Sangare", "Kouadio", "N'Guessan", "Dosso", "Fofana", "Zahui", "Bakayoko", "Angban",
                    "Doumbia", "Kacou", "Yeo")),
            Map.entry("MAR", List.of("El Idrissi", "Benali", "Amrani", "Ziani", "Chafik", "Bouazza", "Lahlou", "Tazi",
                    "Fassi", "Hajji", "Boutaïb", "Mansouri", "Rguibi", "Saadi", "Bensaid", "Alaoui", "Haddad",
                    "Ouazzani", "Moutaouakil", "Khalladi")),
            Map.entry("EGY", List.of("El Sayed", "Abdelrahman", "Fathy", "Hassan", "Mansour", "Gaber", "Hegazy",
                    "Shehata", "Metwally", "Farag", "Younes", "Shaaban", "Khalil", "Abdelaziz", "Gomaa", "Zaki",
                    "Soliman", "Nabil", "Hamdy", "Rady")),
            Map.entry("DZA", List.of("Benzaia", "Mahrezi", "Belaïli", "Brahimi", "Bentaleb", "Feghouli", "Atal",
                    "Bennacer", "Delort", "Ghezzal", "Boudaoui", "Slimani", "Guedioura", "Zeffane", "Bensebaini",
                    "Halliche", "Mandi", "Chafai", "Boulaya", "Sayoud")),
            Map.entry("TUN", List.of("Khazri", "Sliti", "Msakni", "Skhiri", "Chaalali", "Jaziri", "Badri", "Abdi",
                    "Talbi", "Chikhaoui", "Haddadi", "Meriah", "Laidouni", "Hosni", "Rabhi", "Souissi", "Jebali",
                    "Kasraoui", "Bedoui", "Dhaouadi")),
            Map.entry("CMR", List.of("Etoa", "Songo", "Aboubakar", "Ekambi", "Mbeumo", "Njie", "Zambo", "Mbom",
                    "Onana", "Ngamaleu", "Fai", "Kunde", "Oyongo", "Mbella", "Ganago", "Moukandjo", "Bassogog",
                    "Choupo", "Ondoa", "Ngadeu")),
            Map.entry("ZAF", List.of("Ndlovu", "Tshabalala", "Khune", "Radebe", "Tau", "Zungu", "Mokoena", "Dolly",
                    "Mahlangu", "Mashaba", "Williams", "Furman", "Mothiba", "Mokwena", "Mabaso", "Sithole",
                    "Hlongwane", "Dlamini", "Mahlatsi", "Nange"))
    );

    /** Common nicknames, assigned regardless of country - these are generic football nicknames. */
    static final List<String> NICKNAMES = List.of(
            "Le Sorcier", "The Wizard", "Lion", "Professor", "Flash", "General", "Chief", "Rocket", "The Wall",
            "Magic", "Captain", "The Eagle", "Young Lion", "The Engine", "Gazelle"
    );
}
