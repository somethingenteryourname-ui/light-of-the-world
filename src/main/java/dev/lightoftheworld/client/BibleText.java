package dev.lightoftheworld.client;

import java.util.List;

/**
 * The pages of the Holy Bible item: well-known passages from the King James Version (public domain),
 * plus a first page about learning to pray.
 */
public final class BibleText {

    public record Page(String heading, String text) {
    }

    private BibleText() {
    }

    public static final List<Page> PAGES = List.of(
            new Page("THE HOLY BIBLE", "King James Version\n\n\"Thy word is a lamp unto my feet, and a light unto my path.\"\nPsalm 119:105\n\n"
                    + "To learn to pray: read this book inside a church, then pray before you sleep. "
                    + "When you wake, your prayers will be heard."),
            new Page("Genesis 1:1-3", "In the beginning God created the heaven and the earth. And the earth was without form, and void; "
                    + "and darkness was upon the face of the deep. And the Spirit of God moved upon the face of the waters. "
                    + "And God said, Let there be light: and there was light."),
            new Page("Psalm 23:1-4", "The LORD is my shepherd; I shall not want. He maketh me to lie down in green pastures: "
                    + "he leadeth me beside the still waters. He restoreth my soul: he leadeth me in the paths of righteousness "
                    + "for his name's sake. Yea, though I walk through the valley of the shadow of death, I will fear no evil: "
                    + "for thou art with me; thy rod and thy staff they comfort me."),
            new Page("Psalm 23:5-6", "Thou preparest a table before me in the presence of mine enemies: thou anointest my head with oil; "
                    + "my cup runneth over. Surely goodness and mercy shall follow me all the days of my life: "
                    + "and I will dwell in the house of the LORD for ever."),
            new Page("Psalm 46:1  /  Psalm 91:4", "God is our refuge and strength, a very present help in trouble.\n\n"
                    + "He shall cover thee with his feathers, and under his wings shalt thou trust: "
                    + "his truth shall be thy shield and buckler."),
            new Page("Joshua 1:9", "Have not I commanded thee? Be strong and of a good courage; be not afraid, "
                    + "neither be thou dismayed: for the LORD thy God is with thee whithersoever thou goest."),
            new Page("Proverbs 3:5-6", "Trust in the LORD with all thine heart; and lean not unto thine own understanding. "
                    + "In all thy ways acknowledge him, and he shall direct thy paths."),
            new Page("Isaiah 40:31", "But they that wait upon the LORD shall renew their strength; they shall mount up with wings as eagles; "
                    + "they shall run, and not be weary; and they shall walk, and not faint."),
            new Page("Luke 2:10-11", "And the angel said unto them, Fear not: for, behold, I bring you good tidings of great joy, "
                    + "which shall be to all people. For unto you is born this day in the city of David a Saviour, "
                    + "which is Christ the Lord."),
            new Page("Matthew 5:3-6", "Blessed are the poor in spirit: for theirs is the kingdom of heaven. "
                    + "Blessed are they that mourn: for they shall be comforted. Blessed are the meek: for they shall inherit the earth. "
                    + "Blessed are they which do hunger and thirst after righteousness: for they shall be filled."),
            new Page("Matthew 5:7-9", "Blessed are the merciful: for they shall obtain mercy. "
                    + "Blessed are the pure in heart: for they shall see God. "
                    + "Blessed are the peacemakers: for they shall be called the children of God."),
            new Page("Matthew 5:14-16", "Ye are the light of the world. A city that is set on an hill cannot be hid. "
                    + "Neither do men light a candle, and put it under a bushel, but on a candlestick; "
                    + "and it giveth light unto all that are in the house. Let your light so shine before men, "
                    + "that they may see your good works, and glorify your Father which is in heaven."),
            new Page("Matthew 6:9-13", "Our Father which art in heaven, Hallowed be thy name. Thy kingdom come. "
                    + "Thy will be done in earth, as it is in heaven. Give us this day our daily bread. "
                    + "And forgive us our debts, as we forgive our debtors. And lead us not into temptation, "
                    + "but deliver us from evil: For thine is the kingdom, and the power, and the glory, for ever. Amen."),
            new Page("Matthew 6:33  /  7:7", "But seek ye first the kingdom of God, and his righteousness; "
                    + "and all these things shall be added unto you.\n\n"
                    + "Ask, and it shall be given you; seek, and ye shall find; knock, and it shall be opened unto you."),
            new Page("Matthew 11:28", "Come unto me, all ye that labour and are heavy laden, and I will give you rest."),
            new Page("Mark 4:39", "And he arose, and rebuked the wind, and said unto the sea, Peace, be still. "
                    + "And the wind ceased, and there was a great calm."),
            new Page("Matthew 14:28-29", "And Peter answered him and said, Lord, if it be thou, bid me come unto thee on the water. "
                    + "And he said, Come. And when Peter was come down out of the ship, he walked on the water, to go to Jesus."),
            new Page("John 1:1-5", "In the beginning was the Word, and the Word was with God, and the Word was God. "
                    + "The same was in the beginning with God. All things were made by him; and without him was not any thing made "
                    + "that was made. In him was life; and the life was the light of men. And the light shineth in darkness; "
                    + "and the darkness comprehended it not."),
            new Page("John 3:16", "For God so loved the world, that he gave his only begotten Son, that whosoever believeth in him "
                    + "should not perish, but have everlasting life."),
            new Page("John 8:12", "Then spake Jesus again unto them, saying, I am the light of the world: he that followeth me "
                    + "shall not walk in darkness, but shall have the light of life."),
            new Page("John 11:25  /  14:6", "Jesus said unto her, I am the resurrection, and the life: he that believeth in me, "
                    + "though he were dead, yet shall he live.\n\n"
                    + "Jesus saith unto him, I am the way, the truth, and the life."),
            new Page("Romans 8:28", "And we know that all things work together for good to them that love God, "
                    + "to them who are the called according to his purpose."),
            new Page("1 Corinthians 13:4-7", "Charity suffereth long, and is kind; charity envieth not; charity vaunteth not itself, "
                    + "is not puffed up, Doth not behave itself unseemly, seeketh not her own, is not easily provoked, thinketh no evil; "
                    + "Rejoiceth not in iniquity, but rejoiceth in the truth; Beareth all things, believeth all things, "
                    + "hopeth all things, endureth all things."),
            new Page("1 Corinthians 13:13  /  Phil. 4:13", "And now abideth faith, hope, charity, these three; "
                    + "but the greatest of these is charity.\n\n"
                    + "I can do all things through Christ which strengtheneth me."),
            new Page("Matthew 28:20  /  Revelation 21:4", "...and, lo, I am with you alway, even unto the end of the world. Amen.\n\n"
                    + "And God shall wipe away all tears from their eyes; and there shall be no more death, neither sorrow, "
                    + "nor crying, neither shall there be any more pain: for the former things are passed away."));

    public static int spreads() {
        return (PAGES.size() + 1) / 2;
    }
}
