package vn.rikkei.cinemabox.booking;

public interface BookingService {
    BookingResponse create(BookingRequest request);
    BookingResponse cancel(Long bookingId);
}
