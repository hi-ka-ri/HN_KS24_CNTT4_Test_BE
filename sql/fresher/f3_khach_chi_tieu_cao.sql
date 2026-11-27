-- F3. Khách chi tiêu cao (xem đề). Viết MỘT câu SELECT bên dưới, kết thúc bằng dấu ;

SELECT
    c.full_name,
    c.email,
    count(t.id) AS so_lan_dat,
    SUM(t.total_amount) AS tong_chi_tieu
FROM customers c
         INNER JOIN tickets t
                    ON c.id = t.customer_id
WHERE t.status = 'CONFIRMED'
GROUP BY c.id, c.full_name, c.email
HAVING sum(t.total_amount) >= 500000
ORDER BY
    tong_chi_tieu desc ,
    c.email asc ;
