package ru.spbstu.lab;
import java.util.List;

public class Book {
    private String title;
    private String author;
    private int year;
    private boolean isBestseller;
    private List<String> genres;
    private Rating rating;

    // Геттеры и сеттеры
    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public int getYear() {
        return year;
    }

    public void setYear(int year) {
        this.year = year;
    }

    public boolean isBestseller() {
        return isBestseller;
    }

    public void setBestseller(boolean bestseller) {
        isBestseller = bestseller;
    }

    public List<String> getGenres() {
        return genres;
    }

    public void setGenres(List<String> genres) {
        this.genres = genres;
    }

    public Rating getRating() {
        return rating;
    }

    public void setRating(Rating rating) {
        this.rating = rating;
    }

    // Вложенный класс для рейтинга
    public static class Rating {
        private double averageRating;
        private int reviewCount;

        public double getAverageRating() {
            return averageRating;
        }

        public void setAverageRating(double averageRating) {
            this.averageRating = averageRating;
        }

        public int getReviewCount() {
            return reviewCount;
        }

        public void setReviewCount(int reviewCount) {
            this.reviewCount = reviewCount;
        }
    }

    // Класс с наследованием
    public static class Ebook extends Book {
        private String format;
        private boolean drmProtected;

        public String getFormat() {
            return format;
        }

        public void setFormat(String format) {
            this.format = format;
        }

        public boolean isDrmProtected() {
            return drmProtected;
        }

        public void setDrmProtected(boolean drmProtected) {
            this.drmProtected = drmProtected;
        }
    }
}
