package com.hospital.services;

import com.hospital.dto.SpecializationDto;
import com.hospital.entity.Specialization;
import com.hospital.exception.BadRequestException;
import com.hospital.repository.SpecializationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class SpecializationService {

    @Autowired
    private SpecializationRepository specializationRepository;

    public SpecializationDto createSpecialization(SpecializationDto dto) {
        if (specializationRepository.findByNameIgnoreCase(dto.getName().trim()).isPresent()) {
            throw new BadRequestException("Specialization already exists: " + dto.getName());
        }

        Specialization spec = new Specialization();
        spec.setName(dto.getName().trim());
        spec.setDescription(dto.getDescription());

        Specialization saved = specializationRepository.save(spec);
        return toDto(saved);
    }

    public List<SpecializationDto> getAllSpecializations() {
        List<Specialization> list = specializationRepository.findAll();
        List<SpecializationDto> result = new ArrayList<>();
        for (Specialization spec : list) {
            result.add(toDto(spec));
        }
        return result;
    }

    private SpecializationDto toDto(Specialization spec) {
        SpecializationDto dto = new SpecializationDto();
        dto.setId(spec.getId());
        dto.setName(spec.getName());
        dto.setDescription(spec.getDescription());
        return dto;
    }
}
