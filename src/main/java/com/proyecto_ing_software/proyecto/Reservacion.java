package com.proyecto_ing_software.proyecto;

public class Reservacion {
    private String folio;
    private String guestName;
    private String guestPhone;
    private String guestEmail;
    private String arrivalDate;
    private String departureDate;
    private int nights = 1;
    private int adults = 1;
    private int children = 0;
    private String roomType;
    private String roomNumber;
    private String roomDetails;
    private String paymentStatus;
    private String paymentMethod;
    private String notes;



    public Reservacion(String folio, String guestName, String guestPhone, String guestEmail,
                       String arrivalDate, String departureDate, int nights, int adults, int children,
                       String roomType, String roomDetails, String roomNumber, String paymentStatus,
                       String paymentMethod, String notes) {
        this.folio = folio;
        this.guestName = guestName;
        this.guestPhone = guestPhone;
        this.guestEmail = guestEmail;
        this.arrivalDate = arrivalDate;
        this.departureDate = departureDate;
        this.nights = nights;
        this.adults = adults;
        this.children = children;
        this.roomType = roomType;
        this.roomDetails = roomDetails;
        this.roomNumber = roomNumber;
        this.paymentStatus = paymentStatus;
        this.paymentMethod = paymentMethod;
        this.notes = notes;
    }

    public Reservacion() {
    }

    @Override
    public String toString() {
        return "Reservacion{" +
                "folio='" + folio + '\'' +
                ", guestName='" + guestName + '\'' +
                ", guestPhone='" + guestPhone + '\'' +
                ", guestEmail='" + guestEmail + '\'' +
                ", arrivalDate='" + arrivalDate + '\'' +
                ", departureDate='" + departureDate + '\'' +
                ", nights=" + nights +
                ", adults=" + adults +
                ", children=" + children +
                ", roomType='" + roomType + '\'' +
                ", roomNumber='" + roomNumber + '\'' +
                ", roomDetails='" + roomDetails + '\'' +
                ", paymentStatus='" + paymentStatus + '\'' +
                ", paymentMethod='" + paymentMethod + '\'' +
                ", notes='" + notes + '\'' +
                '}';
    }

    public String getFolio() { return folio; }
    public void setFolio(String folio) { this.folio = folio; }
    public String getGuestName() { return guestName; }
    public void setGuestName(String guestName) { this.guestName = guestName; }
    public String getGuestPhone() { return guestPhone; }
    public void setGuestPhone(String guestPhone) { this.guestPhone = guestPhone; }
    public String getGuestEmail() { return guestEmail; }
    public void setGuestEmail(String guestEmail) { this.guestEmail = guestEmail; }
    public String getArrivalDate() { return arrivalDate; }
    public void setArrivalDate(String arrivalDate) { this.arrivalDate = arrivalDate; }
    public String getDepartureDate() { return departureDate; }
    public void setDepartureDate(String departureDate) { this.departureDate = departureDate; }
    public int getNights() { return nights; }
    public void setNights(int nights) { this.nights = nights; }
    public int getAdults() { return adults; }
    public void setAdults(int adults) { this.adults = adults; }
    public int getChildren() { return children; }
    public void setChildren(int children) { this.children = children; }
    public String getRoomType() { return roomType; }
    public void setRoomType(String roomType) { this.roomType = roomType; }
    public String getRoomNumber() { return roomNumber; }
    public void setRoomNumber(String roomNumber) { this.roomNumber = roomNumber; }
    public String getRoomDetails() { return roomDetails; }
    public void setRoomDetails(String roomDetails) { this.roomDetails = roomDetails; }
    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }
    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}