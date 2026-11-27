-- F1. Lệnh CREATE TABLE reviews (xem đề). Chỉ tạo bảng reviews, không sửa bảng có sẵn.
create table reviews (
    id bigint primary key auto_increment,
    constraint fk_reviews_user_id foreign key (customer_id) references users(id),
)