
package com.example.demo.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.example.demo.domain.Property;
import com.example.demo.service.PropertyService;

@Controller
public class HomeController {

    private final PropertyService propertyService;

    public HomeController(PropertyService propertyService) {
        this.propertyService = propertyService;
    }

    @GetMapping({"/", "/results"})
    public String results(
            @RequestParam(required = false) String location,
            @RequestParam(required = false) Double maxPrice,
            @RequestParam(required = false) Integer minGuests,
            @RequestParam(required = false) List<String> propertyTypes,
            @RequestParam(required = false) Boolean allowsPets,
            @RequestParam(required = false) Boolean smokingArea,
            @RequestParam(required = false) Boolean breakfastIncluded,
            @RequestParam(required = false) Boolean parkingSpace,
            @RequestParam(required = false) Boolean restaurant,
            @RequestParam(required = false) Boolean frontDesk,
            @RequestParam(defaultValue = "newest") String sort,
            @RequestParam(defaultValue = "0") int page,
            Model model) {

        Page<Property> propertyPage =
                propertyService.getFilteredProperties(
                        location,
                        maxPrice,
                        minGuests,
                        propertyTypes,
                        allowsPets,
                        smokingArea,
                        breakfastIncluded,
                        parkingSpace,
                        restaurant,
                        frontDesk,
                        sort,
                        page
                );

        // Only the properties from the selected page
        model.addAttribute(
                "properties",
                propertyPage.getContent()
        );

        // Pagination information
        model.addAttribute("propertyPage", propertyPage);

        return "results";
    }
}
