package com.marvelhotel;

import com.marvelhotel.exceptions.RoomNotFoundException;
import com.marvelhotel.exceptions.ValidationException;
import com.marvelhotel.model.Hero;
import com.marvelhotel.model.RoomType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/** White-box unit tests for HotelService: catalog filters and admin operations. */
class HotelServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void seedCreatesTheSevenHeroRooms() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        assertEquals(7, f.hotelService.listRooms().size());
        assertEquals("Stark Tower Suite", f.hotelService.findRoom("R101").getName());
        assertEquals(Hero.SPIDER_MAN, f.hotelService.findRoom("R107").getHero());
    }

    @Test
    void searchFiltersByType() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        var suites = f.hotelService.search(RoomType.SUITE, 1);
        assertEquals(4, suites.size()); // R101, R103, R106, R107
        assertTrue(suites.stream().allMatch(r -> r.getType() == RoomType.SUITE));
    }

    @Test
    void searchFiltersByGuestCount() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        var for4 = f.hotelService.search(null, 4);
        assertEquals(1, for4.size()); // only Asgard Sky Suite sleeps 4
        assertEquals("R103", for4.get(0).getId());
    }

    @Test
    void addRoomAssignsNextSequentialId() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        var room = f.hotelService.addRoom("Sanctum Sanctorum", RoomType.DELUXE,
                2600, 2, Hero.CAPTAIN_AMERICA);
        assertEquals("R108", room.getId());
        assertEquals(8, f.hotelService.listRooms().size());
    }

    @Test
    void addRoomValidatesFields() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        assertThrows(ValidationException.class, () ->
                f.hotelService.addRoom("", RoomType.SUITE, 1000, 2, Hero.HULK));
        assertThrows(ValidationException.class, () ->
                f.hotelService.addRoom("Free Room", RoomType.SUITE, 0, 2, Hero.HULK));
        assertThrows(ValidationException.class, () ->
                f.hotelService.addRoom("Party Hall", RoomType.SUITE, 1000, 5, Hero.HULK));
    }

    @Test
    void updatePriceChangesTheRate() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        f.hotelService.updatePrice("R104", 1750);
        assertEquals(1750, f.hotelService.findRoom("R104").getPricePerNight());
    }

    @Test
    void updatePriceRejectsNonPositive() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        assertThrows(ValidationException.class, () ->
                f.hotelService.updatePrice("R104", -5));
    }

    @Test
    void updatePriceUnknownRoom() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        assertThrows(RoomNotFoundException.class, () ->
                f.hotelService.updatePrice("R404", 1000));
    }

    @Test
    void unavailableRoomsAreHiddenFromAvailabilitySearch() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        f.hotelService.setAvailability("R103", false);
        var free = f.bookingService.searchAvailableRooms(null,
                LocalDate.now().plusDays(5), LocalDate.now().plusDays(7), 4);
        assertTrue(free.isEmpty()); // the only 4-bed room is off the market
    }
}
