package vn.rikkei.cinemabox.booking;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkei.cinemabox.common.InvalidStateException;
import vn.rikkei.cinemabox.common.NotEnoughSeatsException;
import vn.rikkei.cinemabox.common.ResourceNotFoundException;
import vn.rikkei.cinemabox.customer.Customer;
import vn.rikkei.cinemabox.customer.CustomerRepository;
import vn.rikkei.cinemabox.payment.PaymentGateway;
import vn.rikkei.cinemabox.showtime.Showtime;
import vn.rikkei.cinemabox.showtime.ShowtimeRepository;

@Service
public class BookingServiceImpl implements BookingService {

    static final String CONFIRMED = "CONFIRMED";
    static final String CANCELLED = "CANCELLED";

    private final BookingRepository bookingRepository;
    private final CustomerRepository customerRepository;
    private final ShowtimeRepository showtimeRepository;
    private final PaymentGateway paymentGateway;

    public BookingServiceImpl(BookingRepository bookingRepository,
                              CustomerRepository customerRepository,
                              ShowtimeRepository showtimeRepository,
                              PaymentGateway paymentGateway) {
        this.bookingRepository = bookingRepository;
        this.customerRepository = customerRepository;
        this.showtimeRepository = showtimeRepository;
        this.paymentGateway = paymentGateway;
    }

    @Override
    @Transactional
    public BookingResponse create(BookingRequest request) {
        Customer customer = customerRepository.findById(request.customerId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khách hàng id=" + request.customerId()));
        Showtime showtime = showtimeRepository.findById(request.showtimeId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy suất chiếu id=" + request.showtimeId()));

        int quantity = request.quantity();
        long total = showtime.getPrice() * quantity;
        if ("GOLD".equalsIgnoreCase(customer.getMemberLevel())) {
            total = total * 90 / 100; // giảm 10%, chia nguyên = làm tròn xuống tới đồng
        }

        // kiểm tra và trừ ghế trong cùng một câu lệnh.
        int updated = showtimeRepository.decreaseSeatsIfEnough(showtime.getId(), quantity);
        if (updated == 0) {
            throw new NotEnoughSeatsException("Suất chiếu id=" + showtime.getId() + " không còn đủ " + quantity + " ghế");
        }

        // rollback: ghế được hoàn lại, chưa có vé nào được lưu.
        String paymentRef = paymentGateway.charge(customer.getId(), total);

        Booking booking = new Booking();
        booking.setCustomer(customer);
        booking.setShowtime(showtime);
        booking.setQuantity(quantity);
        booking.setTotalAmount(total);
        booking.setStatus(CONFIRMED);
        booking.setPaymentRef(paymentRef);
        return BookingResponse.from(bookingRepository.save(booking));
    }

    @Override
    @Transactional
    public BookingResponse cancel(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vé id=" + bookingId));
        if (bookingRepository.cancelIfConfirmed(bookingId) == 0) {
            throw new InvalidStateException("Vé id=" + bookingId + " không ở trạng thái CONFIRMED");
        }
        showtimeRepository.increaseSeats(booking.getShowtime().getId(), booking.getQuantity());

        booking.setStatus(CANCELLED);
        return BookingResponse.from(booking);
    }
}
