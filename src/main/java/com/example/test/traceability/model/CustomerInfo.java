package com.example.test.traceability.model;

import lombok.*;

@Getter
@Setter
@Builder
@Data
public class CustomerInfo {
    private String firstName;
    private String lastName;
    private String email;
    private String phoneNumber;
    private String address;
    private String city;
    private String state;
    private String postalCode;
    private String country;
    private String countryCode;
    private String countryName;
    private String customerId;

}
