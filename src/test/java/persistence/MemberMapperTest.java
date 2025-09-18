package persistence;

import entities.Member;
import exceptions.DatabaseException;
import exceptions.IllegalInputException;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

//Uncomment the line below, to temporarily disable this test
//@Disabled
class MemberMapperTest {

    private final static String USER = "postgres";
    private final static String PASSWORD = "postgres";
    private final static String URL = "jdbc:postgresql://localhost:5432/sportsclub?currentSchema=test";

    private static Database db;
    private static MemberMapper memberMapper;

    @BeforeAll
    public static void setUpClass() {
        try {
            db = new Database(USER, PASSWORD, URL);
            memberMapper = new MemberMapper(db);
            try (Connection testConnection = db.connect())
            {
                try (Statement stmt = testConnection.createStatement())
                {
                    // The test schema is already created, so we only need to delete/create test tables
                    stmt.execute("DROP TABLE IF EXISTS test.registration");
                    stmt.execute("DROP TABLE IF EXISTS test.team");
                    stmt.execute("DROP TABLE IF EXISTS test.sport");
                    stmt.execute("DROP TABLE IF EXISTS test.member");
                    stmt.execute("DROP TABLE IF EXISTS test.zip");
                    //it the table already exists, we delete it.

                    stmt.execute("DROP SEQUENCE IF EXISTS test.member_member_id_seq CASCADE;");
                    stmt.execute("DROP SEQUENCE IF EXISTS test.sport_sport_id_seq CASCADE;");
                    //it the table already exists, we need to drop the sequences as well

                    // Create tables as copy of original public schema structure
                    stmt.execute("CREATE TABLE test.zip AS (SELECT * from public.zip) WITH NO DATA");
                    stmt.execute("CREATE TABLE test.sport AS (SELECT * from public.sport) WITH NO DATA");
                    stmt.execute("CREATE TABLE test.team AS (SELECT * from public.team) WITH NO DATA");
                    stmt.execute("CREATE TABLE test.member AS (SELECT * from public.member) WITH NO DATA");
                    stmt.execute("CREATE TABLE test.registration AS (SELECT * from public.registration) WITH NO DATA");
                    //as we deleted(dropped) the tables before, we need to recreate them

                    // Create sequences for auto generating id's for members and sports
                    stmt.execute("CREATE SEQUENCE test.member_member_id_seq");
                    //the same with the sequemce
                    stmt.execute("ALTER TABLE test.member ALTER COLUMN member_id SET DEFAULT nextval('test.member_member_id_seq')");
                    //we make sure that the next value is 1.
                    stmt.execute("CREATE SEQUENCE test.sport_sport_id_seq");
                    stmt.execute("ALTER TABLE test.sport ALTER COLUMN sport_id SET DEFAULT nextval('test.sport_sport_id_seq')");
                    //read above

                }
            }
            catch (SQLException throwables)
            {
                System.out.println(throwables.getMessage());
                fail("could not exequte statement"); // catch clause for the statement try catch block
            }

        } catch (ClassNotFoundException e) {
            e.printStackTrace(); // catch clause for the connection try catch block
            fail("Could not establish connection to database");
        }
    }

    @BeforeEach
    void setUp() {
        try (Connection testConnection = db.connect()) {
            try (Statement stmt = testConnection.createStatement() ) {
                // Remove all rows from all tables
                stmt.execute("DELETE FROM test.registration");
                stmt.execute("DELETE FROM test.team");
                stmt.execute("DELETE FROM test.sport");
                stmt.execute("DELETE FROM test.member");
                stmt.execute("DELETE FROM test.zip");
                // delete all rows from each table

                // Reset the sequence number
                stmt.executeQuery("SELECT setval('test.member_member_id_seq', 1)");
                // reset the sequence for propper test handling
                // Insert rows
                stmt.execute("INSERT INTO test.zip VALUES " +
                        "(3700, 'Rønne'), (3730, 'Nexø'), (3740, 'Svanneke'), " +
                        "(3760, 'Gudhjem'), (3770, 'Allinge'), (3782, 'Klemmensker')");

                stmt.execute("INSERT INTO test.member (member_id, member_name, address, zip, gender, year) VALUES " +
                        "(1, 'Hans Sørensen', 'Agernvej 3', 3700, 'm', 2000), " +
                        "(2, 'Jens Kofoed', 'Agrevej 5', 3700, 'm', 2001), " +
                        "(3, 'Peter Hansen', 'Ahlegårdsvejen 7', 3700, 'm', 2002)");

                // Set sequence to continue from the largest member_id
                stmt.execute("SELECT setval('test.member_member_id_seq', COALESCE((SELECT MAX(member_id)+1 FROM test.member), 1), false)");
            }
        } catch (SQLException throwables) {
            fail("Database connection failed 2 ");
        }
    }



    @Test
    void testConnection() throws SQLException {
            assertNotNull(db.connect());
            //testConnection() checks that the conection is not null
    }

    @Test
    void getAllMembers() throws DatabaseException {
//        getAllMembers() returns a DatabaseExecptation  which is selfwritten Exception
        List<Member> members = memberMapper.getAllMembers();
        assertEquals(3, members.size());
//        Since we repeatedly drop all tebles and recreate them with all data
//        we can always assume that the list is of size 3.
        assertEquals(members.get(0), new Member(1,"Hans Sørensen", "Agernvej 3",3700, "Rønne","m",2000));
        assertEquals(members.get(1), new Member(2, "Jens Kofoed","Agrevej 5",3700,"Rønne","m",2001));
        assertEquals(members.get(2), new Member(3, "Peter Hansen","Ahlegårdsvejen 7",3700,"Rønne","m",2002));
//         here again with our Before each and all anotaions we know exactly how the data being put into the database looks like.
    }

    @Test
    void getMemberById() throws DatabaseException {
        //Makes sure that the member is equal to that of member number. 3 in the database.
        assertEquals(new Member(3, "Peter Hansen","Ahlegårdsvejen 7",3700,"Rønne","m",2002), memberMapper.getMemberById(3));
    }

    @Test
    void deleteMember() throws DatabaseException {
        // it removes a member from the database.
        assertTrue(memberMapper.deleteMember(2));
        //afterwords it makes sure that the member is no longer in the database, by making sure that the size of the list is 2.
        assertEquals(2, memberMapper.getAllMembers().size());
    }

    @Test
    void insertMember() throws DatabaseException, IllegalInputException {
        // insertMember() inserts a new member into the database.
        Member m1 = memberMapper.insertMember(new Member("Jon Snow","Wintherfell 3", 3760, "Gudhjem", "m", 1992));
        //makes sure that the member is not null.
        assertNotNull(m1);
        assertEquals(4, memberMapper.getAllMembers().size());
        //makes sure that the list size is 4.
        assertEquals(m1, memberMapper.getMemberById(4));
        //checks that the new member is on position 4.
    }

    @Test
    void updateMember() throws DatabaseException {

        boolean result = memberMapper.updateMember(new Member(2, "Jens Kofoed","Agrevej 5",3760,"Gudhjem","m",1999));
        assertTrue(result);
        Member m1 = memberMapper.getMemberById(2);
        assertEquals(1999,m1.getYear());
        assertEquals(3, memberMapper.getAllMembers().size());
    }

        @Test
    void deleteTwoMembers() throws DatabaseException {
        memberMapper.deleteMember(1);
        memberMapper.deleteMember(2);
        assertEquals(1,memberMapper.getAllMembers().size());
        }
        @Test
    void deleteMemberWithWrongID() throws DatabaseException {
        assertThrows(DatabaseException.class, () ->memberMapper.deleteMember(1234));
        //() = methode
    }
    @Test
    void insertMemberWithWrongGender() throws DatabaseException, IllegalInputException {
        assertThrows(IllegalInputException.class, () -> memberMapper.insertMember(new Member("Jon Snow","Wintherfell 3", 3760, "Gudhjem", "x", 1992)));
    }


}
