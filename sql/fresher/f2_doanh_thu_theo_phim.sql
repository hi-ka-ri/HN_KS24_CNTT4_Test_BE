-- F2. Doanh thu theo phim (xem đề). Viết MỘT câu SELECT bên dưới, kết thúc bằng dấu ;

SELECT
    m.title,
    coalesce(SUM(t.quantity), 0) AS so_ve,
    coalesce(SUM(t.total_amount), 0) AS doanh_thu
FROM movies m
    LEFT JOIN tickets t ON m.id = t.movie_id AND t.status = 'CONFIRMED'
GROUP BY m.id, m.title
ORDER BY doanh_thu DESC,m.title ASC;
