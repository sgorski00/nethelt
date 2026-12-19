package pl.sgorski.nethelt.webapi.notification.infrastructure.mail;

public record EmailMessage(String to, String subject, String textBody, String htmlBody) {}
