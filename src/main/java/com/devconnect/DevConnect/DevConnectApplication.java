package com.devconnect.DevConnect;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.TimeZone;

@SpringBootApplication
public class DevConnectApplication {

	static {
		// Windows JVM maps IST to legacy "Asia/Calcutta", which PostgreSQL rejects in startup packets.
		if ("Asia/Calcutta".equals(TimeZone.getDefault().getID())) {
			TimeZone.setDefault(TimeZone.getTimeZone("Asia/Kolkata"));
		}
	}

	public static void main(String[] args) {

		SpringApplication.run(DevConnectApplication.class, args);
	}

}
