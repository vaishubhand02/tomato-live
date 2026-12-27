package com.tomato.live.dto;

public class RiderOfferResponse {

    private String offer_id;
    private String order_id;

    public RiderOfferResponse() {
    }

    public RiderOfferResponse(String offer_id, String order_id) {
        this.offer_id = offer_id;
        this.order_id = order_id;
    }

    public String getOffer_id() {
        return offer_id;
    }

    public void setOffer_id(String offer_id) {
        this.offer_id = offer_id;
    }

    public String getOrder_id() {
        return order_id;
    }

    public void setOrder_id(String order_id) {
        this.order_id = order_id;
    }
}