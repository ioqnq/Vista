package com.example.demo.service;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.example.demo.domain.Property;
import com.example.demo.domain.PropertyImage;
import com.example.demo.dto.PropertyForm;
import com.example.demo.repository.PropertyImageRepository;
import com.example.demo.repository.PropertyRepository;

@Service
public class PropertyService {

    private final PropertyRepository propertyRepository;
    private final PropertyImageRepository propertyImageRepository;

    public PropertyService(PropertyRepository propertyRepository,
                           PropertyImageRepository propertyImageRepository) {
        this.propertyRepository = propertyRepository;
        this.propertyImageRepository = propertyImageRepository;
    }

    public List<Property> getAllProperties() {
        return propertyRepository.findAll();
    }

    public List<Property> searchProperties(String location) {
        if (location == null || location.isBlank()) {
            return propertyRepository.findAll();
        }
        return propertyRepository.findByLocationContainingIgnoreCase(location);
    }

    public Page<Property> getFilteredProperties(
            String location,
            Double maxPrice,
            Integer minGuests,
            List<String> propertyTypes,
            Boolean allowsPets,
            Boolean smokingArea,
            Boolean breakfast,
            Boolean parking,
            Boolean restaurant,
            Boolean frontDesk,
            LocalDate checkIn,
            LocalDate checkOut,
            String sortType,
            int page) {

        // Empty location means no location filter
        if (location != null && location.isBlank()) {
            location = null;
        }

        // Include all property types by default
        if (propertyTypes == null || propertyTypes.isEmpty()) {
            propertyTypes = List.of(
                    "VILLA",
                    "HOTEL_ROOM",
                    "APARTMENT",
                    "HOUSE",
                    "CABIN"
            );
        }

        // Preserve the existing sorting functionality
        Sort sort;

        if ("priceAsc".equals(sortType)) {
            sort = Sort.by(Sort.Direction.ASC, "pricePerNight")
                    .and(Sort.by("id"));

        } else if ("priceDesc".equals(sortType)) {
            sort = Sort.by(Sort.Direction.DESC, "pricePerNight")
                    .and(Sort.by("id"));

        } else if ("ratingDesc".equals(sortType)) {
            sort = Sort.by(Sort.Direction.DESC, "rating")
                    .and(Sort.by("id"));

        } else {
            sort = Sort.by(Sort.Direction.DESC, "id");
        }

        // Display 9 properties per page
        int pageSize = 9;

        // Pages start from 0 in Spring Data
        int safePage = Math.max(page, 0);

        Pageable pageable = PageRequest.of(
                safePage,
                pageSize,
                sort
        );

        return propertyRepository.findWithFilters(
                location,
                maxPrice,
                minGuests,
                propertyTypes,
                allowsPets,
                smokingArea,
                breakfast,
                parking,
                restaurant,
                frontDesk,
                checkIn,
                checkOut,
                checkIn == null ? null : checkIn.toString(),
                checkOut == null ? null : checkOut.toString(),
                pageable
        );
    }
    
    public Property getPropertyById(Long id) {
        return propertyRepository.findById(id).orElse(null);
    }

    public List<Property> getPropertiesForHost(String hostEmail) {
        return propertyRepository.findByHostEmail(hostEmail);
    }

    public Property save(Property property) {
        return propertyRepository.save(property);
    }

    public void saveProperty(PropertyForm form, List<MultipartFile> images, String hostEmail) {
        String uploadDir = System.getProperty("user.dir") + "/uploads/";

        File uploadFolder = new File(uploadDir);
        if (!uploadFolder.exists()) {
            uploadFolder.mkdirs();
        }

        if (images == null || images.isEmpty()) {
            throw new RuntimeException("At least one image is required");
        }

        List<String> uploadedUrls = new ArrayList<>();

        for (MultipartFile image : images) {
            if (!image.isEmpty()) {
                String uniqueFilename = UUID.randomUUID() + "_" + image.getOriginalFilename();
                try {
                    image.transferTo(new File(uploadDir + uniqueFilename));
                    uploadedUrls.add("/uploads/" + uniqueFilename);
                } catch (IOException e) {
                    throw new RuntimeException("Failed to save image", e);
                }
            }
        }

        if (uploadedUrls.isEmpty()) {
            throw new RuntimeException("At least one valid image is required");
        }

        Property property = new Property();
        property.setName(form.getName());
        property.setLocation(form.getLocation());
        property.setPricePerNight(form.getPricePerNight());
        property.setMaxGuests(form.getMaxGuests());
        property.setPropertyType(form.getPropertyType());
        property.setDescription(form.getDescription());

        // Original Booleans
        property.setBreakfastIncluded(form.isBreakfastIncluded());
        property.setAllowsPets(form.isAllowsPets());
        property.setParkingSpace(form.isParkingSpace());

        property.setSmokingArea(false);
        property.setRestaurant(false);
        property.setFrontDesk(false);

        property.setHostEmail(hostEmail);
        property.setRating(0.0);

        property.setImageUrl(uploadedUrls.get(0));

        Property savedProperty = propertyRepository.save(property);

        for (String imageUrl : uploadedUrls) {
            PropertyImage propertyImage = new PropertyImage();
            propertyImage.setImageUrl(imageUrl);
            propertyImage.setProperty(savedProperty);
            propertyImageRepository.save(propertyImage);
        }
    }
}