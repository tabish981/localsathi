package com.localsathi.app.data;

import com.localsathi.app.R;
import com.localsathi.app.model.CityPlace;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MumbaiPlacesData {

    public static List<CityPlace> getAllPlaces() {
        List<CityPlace> list = new ArrayList<>();
        list.add(new CityPlace("marine_drive", "Marine Drive",
                "A 3.6 km long C-shaped promenade, famously known as the Queen's Necklace.",
                R.drawable.marine_drive, 18.9430, 72.8238, "South", "Beaches",
                "5:30 PM – 9:30 PM", "Free", "Marine Lines / Churchgate",
                "🌊 High-tide spray on promenade during monsoon swells; stay behind tetrapods."));

        list.add(new CityPlace("girgaon_chowpatty", "Girgaon Chowpatty",
                "Famous public beach known for sunsets and Mumbai's iconic street food.",
                R.drawable.girgaon_chowpatty, 18.9542, 72.8120, "South", "Beaches",
                "5:00 PM – 8:30 PM", "Free", "Charni Road",
                "🌊 Avoid deep water during high tide or monsoon red-flag days."));

        list.add(new CityPlace("gateway_of_india", "Gateway of India",
                "A historic monument built during the British Raj, overlooking the Arabian Sea.",
                R.drawable.gateway_of_india, 18.9220, 72.8347, "South", "Heritage",
                "7:00 AM – 10:00 AM / Evening", "Free", "Churchgate / CSMT",
                "👥 Very crowded on weekends; early mornings are best for photos."));

        list.add(new CityPlace("siddhivinayak", "Siddhivinayak Temple",
                "A revered temple dedicated to Lord Ganesha, attracting millions of devotees.",
                R.drawable.siddhivinayak, 19.0169, 72.8306, "Central", "Temples",
                "5:30 AM – 8:00 AM", "Free", "Dadar / Prabhadevi",
                "🙏 Heavy crowd on Tuesdays; bags/cameras may require locker storage."));

        list.add(new CityPlace("sea_link", "Bandra-Worli Sea Link",
                "A cable-stayed bridge that is a modern architectural landmark of Mumbai.",
                R.drawable.sea_link, 19.0400, 72.8150, "Central", "Culture & Hangouts",
                "6:00 PM – 10:00 PM", "₹100+ vehicle toll", "Bandra / Dadar",
                "🚗 Vehicles only (no pedestrians or 2/3-wheelers allowed on the bridge)."));

        list.add(new CityPlace("juhu_beach", "Juhu Beach",
                "Popular shoreline known for its festive atmosphere and Pav Bhaji / Bhel food stalls.",
                R.drawable.juhu_beach, 19.1075, 72.8263, "West", "Beaches",
                "5:00 PM – 8:30 PM", "Free", "Vile Parle / Andheri",
                "🌊 Check high-tide timings before walking far out; lively street-food stalls."));

        list.add(new CityPlace("kanheri_caves", "Kanheri Caves",
                "Ancient Buddhist rock-cut monuments located within Sanjay Gandhi National Park.",
                R.drawable.kanheri_caves, 19.2063, 72.9065, "North", "Heritage",
                "8:00 AM – 1:00 PM", "₹25 (Caves) + Park entry", "Borivali (E)",
                "🚫 Closed on Mondays. Carry water & wear grip footwear during monsoon."));

        list.add(new CityPlace("colaba_causeway", "Colaba Causeway",
                "A bustling street market perfect for shopping and vintage cafe hopping.",
                R.drawable.colaba_causeway, 18.9198, 72.8313, "South", "Markets",
                "11:00 AM – 8:00 PM", "Free", "Churchgate / CSMT",
                "🛍️ Bargain politely on street stalls; busiest after 4:00 PM."));

        list.add(new CityPlace("haji_ali", "Haji Ali Dargah",
                "A majestic Indo-Islamic shrine located on an islet off the coast of Worli.",
                R.drawable.haji_ali, 18.9827, 72.8089, "Central", "Temples",
                "Low tide · 6:00 AM – 9:00 PM", "Free", "Mahalaxmi",
                "🌊 Causeway closes during high tide—check tide times before visiting."));

        list.add(new CityPlace("csmt", "Chhatrapati Shivaji Maharaj Terminus",
                "A historic Victorian Gothic railway station and UNESCO World Heritage Site.",
                R.drawable.csmt, 18.9400, 72.8353, "South", "Heritage",
                "6:30 PM – 9:30 PM (Lit facade)", "Free", "CSMT (Central/Harbour)",
                "🚆 Major rail hub—avoid 8:30–11 AM & 5:30–8:30 PM commuter crush."));

        list.add(new CityPlace("mani_bhavan", "Mani Bhavan",
                "The former residence of Mahatma Gandhi and a memorial museum dedicated to his life.",
                R.drawable.mani_bhavan, 18.9598, 72.8115, "South", "Heritage",
                "9:30 AM – 5:30 PM", "₹20", "Grant Road",
                "ℹ️ Quiet museum space; allow 45–60 minutes for exhibits."));

        list.add(new CityPlace("mount_mary", "Mount Mary Church",
                "A beautiful Roman Catholic Basilica situated on a scenic hill in Bandra.",
                R.drawable.mount_mary, 19.0468, 72.8213, "West", "Temples",
                "8:00 AM – 7:00 PM", "Free", "Bandra (W)",
                "🙏 Heavy crowds during September Bandra Fair week."));

        list.add(new CityPlace("carter_road", "Carter Road Promenade",
                "A popular seaside walkway in Bandra, ideal for evening strolls and cafes.",
                R.drawable.carter_road, 19.0682, 72.8211, "West", "Culture & Hangouts",
                "5:30 PM – 10:30 PM", "Free", "Bandra / Khar Road",
                "🌊 Sunset promenade with cafes; high-tide spray during monsoon."));

        list.add(new CityPlace("national_park", "Sanjay Gandhi National Park",
                "A vast protected green forest in North Mumbai, home to diverse flora and fauna.",
                R.drawable.national_park, 19.2288, 72.9182, "North", "Nature & Parks",
                "7:30 AM – 12:00 PM", "~₹95 Adult", "Borivali (E) / Rashtriya Udyan Metro",
                "🚫 Closed on Mondays. Last entry ~5:30 PM; stick to marked trails."));

        list.add(new CityPlace("pagoda", "Global Vipassana Pagoda",
                "A monument for peace featuring the world's largest stone dome without pillars.",
                R.drawable.pagoda, 19.2274, 72.8055, "North", "Temples",
                "9:00 AM – 6:30 PM", "Free (Ferry extra)", "Borivali / Bhayandar + Ferry",
                "ℹ️ Maintain silence inside the meditation dome; ferries run from Gorai."));

        list.add(new CityPlace("nehru_science", "Nehru Science Centre",
                "India's largest interactive science center with engaging exhibits for all ages.",
                R.drawable.nehru_science, 18.9902, 72.8193, "Central", "Culture & Hangouts",
                "10:00 AM – 5:00 PM", "₹70+ (Shows extra)", "Mahalaxmi / Lower Parel",
                "ℹ️ Open daily 9:30 AM – 6:00 PM; book 3D/planetarium shows early."));

        list.add(new CityPlace("worli_fort", "Worli Fort",
                "A historic fort offering panoramic views of the sea and the Bandra-Worli Sea Link.",
                R.drawable.worli_fort, 19.0234, 72.8166, "Central", "Heritage",
                "7:00 AM – 9:30 AM / 4:30 PM – 6:30 PM", "Free", "Lower Parel / Dadar",
                "🌊 Slippery stone steps during monsoon rain; watch sea spray."));

        list.add(new CityPlace("elephanta_caves", "Elephanta Caves",
                "UNESCO World Heritage island site with ancient rock-cut Shiva cave temples.",
                R.drawable.elephanta, 18.9633, 72.9315, "South", "Heritage",
                "9:00 AM – 2:00 PM", "₹40 + ~₹260 Ferry", "Gateway of India Ferry",
                "🚫 Closed on Mondays! Ferries pause during severe monsoon weather."));

        list.add(new CityPlace("chor_bazaar", "Chor Bazaar",
                "One of India's largest vintage markets, famous for antiques and collectibles.",
                R.drawable.chor_bazaar, 18.9602, 72.8258, "South", "Markets",
                "11:00 AM – 6:00 PM", "Free", "Sandhurst Road / Grant Road",
                "🛍️ Peak antique market on Friday mornings; keep pockets/bags secure."));

        list.add(new CityPlace("high_street_phoenix", "High Street Phoenix",
                "Premier shopping, dining, and entertainment mall complex in Lower Parel.",
                R.drawable.phoenix_mall, 18.9943, 72.8247, "Central", "Culture & Hangouts",
                "12:00 PM – 10:00 PM", "Free", "Lower Parel / Currey Road",
                "☔ Great indoor refuge during heavy Mumbai monsoon downpours."));

        list.add(new CityPlace("dharavi", "Dharavi",
                "A bustling hub famous for pottery, leathercraft, and resilient small industries.",
                R.drawable.dharavi, 19.0435, 72.8539, "Central", "Culture & Hangouts",
                "9:30 AM – 4:00 PM", "Free (Guided tours paid)", "Mahim / Sion",
                "ℹ️ Book ethical community-led walking tours & respect local privacy."));

        list.add(new CityPlace("versova_beach", "Versova Beach",
                "Scenic Andheri coastline famous for community cleanups and peaceful sunsets.",
                R.drawable.versova, 19.1311, 72.8123, "West", "Beaches",
                "5:00 PM – 7:30 PM", "Free", "Versova Metro",
                "🌊 Quieter sunset spot; avoid swimming during high tide & monsoon."));

        list.add(new CityPlace("prithvi_theatre", "Prithvi Theatre",
                "Mumbai's iconic performing arts theatre and beloved Juhu courtyard cafe.",
                R.drawable.prithvi, 19.1065, 72.8259, "West", "Culture & Hangouts",
                "5:30 PM – 9:30 PM", "Cafe free · Shows ₹200+", "Vile Parle / Andheri",
                "🎭 Theatre closed on Mondays; Prithvi Café is iconic for Irish coffee."));

        list.add(new CityPlace("powai_lake", "Powai Lake",
                "Scenic lakeside promenade in North Mumbai surrounded by hills and IIT Bombay.",
                R.drawable.powai_lake, 19.1245, 72.9063, "North", "Nature & Parks",
                "6:30 AM – 9:00 AM / Sunset", "Free", "Kanjurmarg / Saki Naka Metro",
                "⚠️ Stay on lakeside promenade—do not enter the lake water."));

        list.add(new CityPlace("aksa_beach", "Aksa Beach",
                "Quiet northern beach in Malad ideal for coastal views and evening breeze.",
                R.drawable.aksa_beach, 19.1764, 72.7937, "North", "Beaches",
                "4:30 PM – 7:00 PM", "Free", "Malad (W) + BEST Bus",
                "🌊 Strong rip currents—strictly avoid swimming even at low tide."));

        return list;
    }

    /** Offline intelligent reply for LocalSathi AI chatbot */
    public static String generateOfflineBotReply(String query) {
        if (query == null) return "";
        String low = query.toLowerCase(Locale.ROOT).trim();

        for (CityPlace p : getAllPlaces()) {
            if (low.contains(p.title.toLowerCase(Locale.ROOT))) {
                return p.title + " (" + p.region + " Mumbai)\n"
                        + "⏰ Best Time: " + p.bestTime + "\n"
                        + "🎟️ Entry: " + p.entryFee + "\n"
                        + "🚆 Nearest Station: " + p.nearestStation + "\n\n"
                        + p.description + "\n" + p.advisory;
            }
        }

        if (low.contains("beach")) {
            return "Top Mumbai beaches: Marine Drive, Girgaon Chowpatty, Juhu Beach, Versova Beach, and Aksa Beach. Check high-tide advisories in City Guide!";
        }
        if (low.contains("market") || low.contains("shop")) {
            return "Best Mumbai shopping spots: Colaba Causeway, Chor Bazaar (Friday mornings), and High Street Phoenix Mall.";
        }
        if (low.contains("temple") || low.contains("religious") || low.contains("church") || low.contains("dargah")) {
            return "Spiritual landmarks in Mumbai: Siddhivinayak Temple, Haji Ali Dargah (check low tide), Mount Mary Church, and Global Vipassana Pagoda.";
        }
        if (low.contains("south") || low.contains("colaba") || low.contains("csmt")) {
            return "South Mumbai highlights: Gateway of India, Marine Drive, CSMT, Colaba Causeway, Girgaon Chowpatty, Mani Bhavan, and Elephanta Caves. Note: Auto-rickshaws are not allowed in South Mumbai—use Kaali-Peeli taxis (min ₹28) or Local Trains.";
        }
        if (low.contains("fare") || low.contains("taxi") || low.contains("auto") || low.contains("train") || low.contains("metro")) {
            return "Mumbai Fare Guide:\n• Local Train (2nd Class): ₹5–₹40\n• Metro: ₹10–₹70\n• BEST Bus: ₹5–₹30\n• Kaali-Peeli Taxi: ₹28 min (1.5 km)\n• Suburban Auto: ₹23 min (suburbs only)\n• Night Fare (12 AM–5 AM): +25%.";
        }
        if (low.contains("hi") || low.contains("hello") || low.contains("help")) {
            return "Hello! Ask me about Mumbai beaches, temples, markets, Local Train/Taxi fares, or any spot like 'Marine Drive' or 'Elephanta Caves'.";
        }
        return null;
    }
}
