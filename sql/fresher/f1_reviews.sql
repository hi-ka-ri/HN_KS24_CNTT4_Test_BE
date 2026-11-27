-- F1. Lệnh CREATE TABLE reviews (xem đề). Chỉ tạo bảng reviews, không sửa bảng có sẵn.

CREATE TABLE reviews (
                         id bigint primary key auto_increment,
                         customer_id bigint NOT NULL,
                         movie_id bigint NOT NULL,
                         constraint fk_reviews_user_id foreign key (customer_id) references users(id),
                         constraint fk_reviews_movie_id foreign key (movie_id) references movies(id),
                         rating int not null check (rating >= 1 and rating <= 5),
                         content varchar(500),
                         created_at timestamp not null default current_timestamp,
                         CONSTRAINT uk_reviews_customer_movie unique (customer_id, movie_id)
);
