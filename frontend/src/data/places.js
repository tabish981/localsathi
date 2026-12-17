/* Import local images from the assets folder */
import marine from "../assets/city/marine-drive.jpg";
import chowpatty from "../assets/city/girgaon-chowpatty.jpg";
import gateway from "../assets/city/gateway-of-india.jpg";
import siddhi from "../assets/city/siddhivinayak.jpg";
import sealink from "../assets/city/sea-link.jpg";
import juhu from "../assets/city/juhu-beach.jpg";
import kanheri from "../assets/city/kanheri-caves.jpg";
import colaba from "../assets/city/colaba-causeway.jpg";
import hajiAli from "../assets/city/haji-ali.jpg";
import csmt from "../assets/city/csmt.jpg";
import maniBhavan from "../assets/city/mani-bhavan.jpg";
import mountMary from "../assets/city/mount-mary.jpg";
import carterRoad from "../assets/city/carter-road.jpg";
import nationalPark from "../assets/city/national-park.jpg";
import pagoda from "../assets/city/pagoda.jpg";
import nehruScience from "../assets/city/nehru-science.jpg";
import worliFort from "../assets/city/worli-fort.jpg";
import elephanta from "../assets/city/elephanta.jpg";
import chorBazaar from "../assets/city/chor-bazaar.jpg";
import phoenixMall from "../assets/city/phoenix-mall.jpg";
import dharavi from "../assets/city/dharavi.jpg";
import versova from "../assets/city/versova.jpg";
import prithvi from "../assets/city/prithvi.jpg";
import powaiLake from "../assets/city/powai-lake.jpg";
import aksaBeach from "../assets/city/aksa-beach.jpg";

export const PLACES = [
  {
    key: "marine_drive",
    image: marine,
    lat: 18.9430,
    lng: 72.8238,
    region: "South",
    category: "Beaches",
    bestTime: "5:30 PM – 9:30 PM",
    entryFee: "Free",
    nearestStation: "Marine Lines / Churchgate",
    advisory: "🌊 High-tide spray on promenade during monsoon swells; stay behind tetrapods."
  },
  {
    key: "girgaon_chowpatty",
    image: chowpatty,
    lat: 18.9542,
    lng: 72.8120,
    region: "South",
    category: "Beaches",
    bestTime: "5:00 PM – 8:30 PM",
    entryFee: "Free",
    nearestStation: "Charni Road",
    advisory: "🌊 Avoid deep water during high tide or monsoon red-flag days."
  },
  {
    key: "gateway_of_india",
    image: gateway,
    lat: 18.9220,
    lng: 72.8347,
    region: "South",
    category: "Heritage",
    bestTime: "7:00 AM – 10:00 AM / Evening",
    entryFee: "Free",
    nearestStation: "Churchgate / CSMT",
    advisory: "👥 Very crowded on weekends; early mornings are best for photos."
  },
  {
    key: "siddhivinayak",
    image: siddhi,
    lat: 19.0169,
    lng: 72.8306,
    region: "Central",
    category: "Temples",
    bestTime: "5:30 AM – 8:00 AM",
    entryFee: "Free",
    nearestStation: "Dadar / Prabhadevi",
    advisory: "🙏 Heavy crowd on Tuesdays; bags/cameras may require locker storage."
  },
  {
    key: "sea_link",
    image: sealink,
    lat: 19.0400,
    lng: 72.8150,
    region: "Central",
    category: "Culture & Hangouts",
    bestTime: "6:00 PM – 10:00 PM",
    entryFee: "₹100+ vehicle toll",
    nearestStation: "Bandra / Dadar",
    advisory: "🚗 Vehicles only (no pedestrians or 2/3-wheelers allowed on the bridge)."
  },
  {
    key: "juhu_beach",
    image: juhu,
    lat: 19.1075,
    lng: 72.8263,
    region: "West",
    category: "Beaches",
    bestTime: "5:00 PM – 8:30 PM",
    entryFee: "Free",
    nearestStation: "Vile Parle / Andheri",
    advisory: "🌊 Check high-tide timings before walking far out; lively street-food stalls."
  },
  {
    key: "kanheri_caves",
    image: kanheri,
    lat: 19.2063,
    lng: 72.9065,
    region: "North",
    category: "Heritage",
    bestTime: "8:00 AM – 1:00 PM",
    entryFee: "₹25 (Caves) + Park entry",
    nearestStation: "Borivali (E)",
    advisory: "🚫 Closed on Mondays. Carry water & wear grip footwear during monsoon."
  },
  {
    key: "colaba_causeway",
    image: colaba,
    lat: 18.9198,
    lng: 72.8313,
    region: "South",
    category: "Markets",
    bestTime: "11:00 AM – 8:00 PM",
    entryFee: "Free",
    nearestStation: "Churchgate / CSMT",
    advisory: "🛍️ Bargain politely on street stalls; busiest after 4:00 PM."
  },
  {
    key: "haji_ali",
    image: hajiAli,
    lat: 18.9827,
    lng: 72.8089,
    region: "Central",
    category: "Temples",
    bestTime: "Low tide · 6:00 AM – 9:00 PM",
    entryFee: "Free",
    nearestStation: "Mahalaxmi",
    advisory: "🌊 Causeway closes during high tide—check tide times before visiting."
  },
  {
    key: "csmt",
    image: csmt,
    lat: 18.9400,
    lng: 72.8353,
    region: "South",
    category: "Heritage",
    bestTime: "6:30 PM – 9:30 PM (Lit facade)",
    entryFee: "Free (Museum tour extra)",
    nearestStation: "CSMT (Central/Harbour)",
    advisory: "🚆 Major rail hub—avoid 8:30–11 AM & 5:30–8:30 PM commuter crush."
  },
  {
    key: "mani_bhavan",
    image: maniBhavan,
    lat: 18.9598,
    lng: 72.8115,
    region: "South",
    category: "Heritage",
    bestTime: "9:30 AM – 5:30 PM",
    entryFee: "₹20",
    nearestStation: "Grant Road",
    advisory: "ℹ️ Quiet museum space; allow 45–60 minutes for exhibits."
  },
  {
    key: "mount_mary",
    image: mountMary,
    lat: 19.0468,
    lng: 72.8213,
    region: "West",
    category: "Temples",
    bestTime: "8:00 AM – 7:00 PM",
    entryFee: "Free",
    nearestStation: "Bandra (W)",
    advisory: "🙏 Heavy crowds during September Bandra Fair week."
  },
  {
    key: "carter_road",
    image: carterRoad,
    lat: 19.0682,
    lng: 72.8211,
    region: "West",
    category: "Culture & Hangouts",
    bestTime: "5:30 PM – 10:30 PM",
    entryFee: "Free",
    nearestStation: "Bandra / Khar Road",
    advisory: "🌊 Sunset promenade with cafes; high-tide spray during monsoon."
  },
  {
    key: "national_park",
    image: nationalPark,
    lat: 19.2288,
    lng: 72.9182,
    region: "North",
    category: "Nature & Parks",
    bestTime: "7:30 AM – 12:00 PM",
    entryFee: "~₹95 Adult",
    nearestStation: "Borivali (E) / Rashtriya Udyan Metro",
    advisory: "🚫 Closed on Mondays. Last entry ~5:30 PM; stick to marked trails."
  },
  {
    key: "pagoda",
    image: pagoda,
    lat: 19.2274,
    lng: 72.8055,
    region: "North",
    category: "Temples",
    bestTime: "9:00 AM – 6:30 PM",
    entryFee: "Free (Ferry extra)",
    nearestStation: "Borivali / Bhayandar + Ferry",
    advisory: "ℹ️ Maintain silence inside the meditation dome; ferries run from Gorai."
  },
  {
    key: "nehru_science",
    image: nehruScience,
    lat: 18.9902,
    lng: 72.8193,
    region: "Central",
    category: "Culture & Hangouts",
    bestTime: "10:00 AM – 5:00 PM",
    entryFee: "₹70+ (Shows extra)",
    nearestStation: "Mahalaxmi / Lower Parel",
    advisory: "ℹ️ Open daily 9:30 AM – 6:00 PM; book 3D/planetarium shows early."
  },
  {
    key: "worli_fort",
    image: worliFort,
    lat: 19.0234,
    lng: 72.8166,
    region: "Central",
    category: "Heritage",
    bestTime: "7:00 AM – 9:30 AM / 4:30 PM – 6:30 PM",
    entryFee: "Free",
    nearestStation: "Lower Parel / Dadar",
    advisory: "🌊 Slippery stone steps during monsoon rain; watch sea spray."
  },
  {
    key: "elephanta_caves",
    image: elephanta,
    lat: 18.9633,
    lng: 72.9315,
    region: "South",
    category: "Heritage",
    bestTime: "9:00 AM – 2:00 PM",
    entryFee: "₹40 (Indians) + ~₹260 Ferry",
    nearestStation: "Gateway of India Ferry",
    advisory: "🚫 Closed on Mondays! Ferries pause during severe monsoon weather."
  },
  {
    key: "chor_bazaar",
    image: chorBazaar,
    lat: 18.9602,
    lng: 72.8258,
    region: "South",
    category: "Markets",
    bestTime: "11:00 AM – 6:00 PM",
    entryFee: "Free",
    nearestStation: "Sandhurst Road / Grant Road",
    advisory: "🛍️ Peak antique market on Friday mornings; keep pockets/bags secure."
  },
  {
    key: "high_street_phoenix",
    image: phoenixMall,
    lat: 18.9943,
    lng: 72.8247,
    region: "Central",
    category: "Culture & Hangouts",
    bestTime: "12:00 PM – 10:00 PM",
    entryFee: "Free",
    nearestStation: "Lower Parel / Currey Road",
    advisory: "☔ Great indoor refuge during heavy Mumbai monsoon downpours."
  },
  {
    key: "dharavi",
    image: dharavi,
    lat: 19.0435,
    lng: 72.8539,
    region: "Central",
    category: "Culture & Hangouts",
    bestTime: "9:30 AM – 4:00 PM",
    entryFee: "Free (Guided tours paid)",
    nearestStation: "Mahim / Sion",
    advisory: "ℹ️ Book ethical community-led walking tours & respect local privacy."
  },
  {
    key: "versova_beach",
    image: versova,
    lat: 19.1311,
    lng: 72.8123,
    region: "West",
    category: "Beaches",
    bestTime: "5:00 PM – 7:30 PM",
    entryFee: "Free",
    nearestStation: "Versova Metro",
    advisory: "🌊 Quieter sunset spot; avoid swimming during high tide & monsoon."
  },
  {
    key: "prithvi_theatre",
    image: prithvi,
    lat: 19.1065,
    lng: 72.8259,
    region: "West",
    category: "Culture & Hangouts",
    bestTime: "5:30 PM – 9:30 PM",
    entryFee: "Café free · Shows ₹200+",
    nearestStation: "Vile Parle / Andheri",
    advisory: "🎭 Theatre closed on Mondays; Prithvi Café is iconic for Irish coffee."
  },
  {
    key: "powai_lake",
    image: powaiLake,
    lat: 19.1245,
    lng: 72.9063,
    region: "North",
    category: "Nature & Parks",
    bestTime: "6:30 AM – 9:00 AM / Sunset",
    entryFee: "Free",
    nearestStation: "Kanjurmarg / Saki Naka Metro",
    advisory: "⚠️ Stay on lakeside promenade—do not enter the lake water."
  },
  {
    key: "aksa_beach",
    image: aksaBeach,
    lat: 19.1764,
    lng: 72.7937,
    region: "North",
    category: "Beaches",
    bestTime: "4:30 PM – 7:00 PM",
    entryFee: "Free",
    nearestStation: "Malad (W) + BEST Bus",
    advisory: "🌊 Strong rip currents—strictly avoid swimming even at low tide."
  }
];
