package vn.rikkei.cinemabox.showtime;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ShowtimeRepository extends JpaRepository<Showtime, Long> {


    @Modifying
    @Query("update Showtime s set s.availableSeats = s.availableSeats - :qty "
            + "where s.id = :id and s.availableSeats >= :qty")
    int decreaseSeatsIfEnough(@Param("id") Long id, @Param("qty") int qty);

    @Modifying
    @Query("update Showtime s set s.availableSeats = s.availableSeats + :qty where s.id = :id")
    int increaseSeats(@Param("id") Long id, @Param("qty") int qty);
}