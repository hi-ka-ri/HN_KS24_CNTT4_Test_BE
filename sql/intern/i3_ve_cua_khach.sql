-- I3. Vé đã xác nhận của khách an.nguyen@example.com (xem đề). Viết MỘT câu SELECT bên dưới, kết thúc bằng dấu ;
select
    b.id AS booking_id,
    m.title AS title,
    s.start_time,
    b.quantity,
    b.total_amount
from bookings b
         join customers c ON b.customer_id = c.id
         join showtimes s ON b.showtime_id = s.id
         join movies m ON s.movie_id = m.id
where c.email = 'an.nguyen@example.com'
  AND b.status = 'CONFIRMED'
ORDER BY s.start_time ASC;