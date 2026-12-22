
/*
 * Copyright 2026 Jose Morales contact@josdem.io
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.josdem.vetlog.controller

import com.josdem.vetlog.controller.PetControllerTest.Companion.PET_UUID
import com.josdem.vetlog.enums.PetStatus
import com.josdem.vetlog.enums.PetType
import com.josdem.vetlog.enums.VaccinationStatus
import com.josdem.vetlog.enums.WeightUnits
import com.josdem.vetlog.model.Vaccination
import com.josdem.vetlog.repository.PetRepository
import com.josdem.vetlog.repository.VaccinationRepository
import jakarta.transaction.Transactional
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInfo
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.mock.web.MockMultipartFile
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.model
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.view
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.web.context.WebApplicationContext
import java.time.LocalDate

@SpringBootTest
@AutoConfigureMockMvc
class VaccinationControllerTest {
    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var petRepository: PetRepository

    @Autowired
    private lateinit var vaccinationRepository: VaccinationRepository

    @Autowired
    private lateinit var webApplicationContext: WebApplicationContext

    private val log = LoggerFactory.getLogger(this::class.java)

    private val image =
        MockMultipartFile(
            "mockImage",
            "image.jpg",
            "image/jpeg",
            "image".toByteArray(),
        )

    @BeforeEach
    fun setUp() {
        mockMvc =
            MockMvcBuilders
                .webAppContextSetup(webApplicationContext)
                .apply { springSecurity() }
                .build()
    }

    @Test
    @Transactional
    @WithMockUser(username = "josdem", password = "12345678", roles = ["USER"])
    fun `should list applied vaccinations by pet uuid`(testInfo: TestInfo) {
        log.info(testInfo.displayName)

        registerPet()

        val pet =
            petRepository
                .findByUuid(PET_UUID)
                .orElseThrow { RuntimeException("Pet not found") }

        vaccinationRepository.save(
            Vaccination(
                null,
                "Rabies",
                LocalDate.of(2026, 1, 15),
                VaccinationStatus.APPLIED,
                pet,
            ),
        )

        val request =
            get("/vaccination/list")
                .param("uuid", PET_UUID)

        mockMvc
            .perform(request)
            .andExpect(status().isOk())
            .andExpect(model().attributeExists("vaccinations"))
            .andExpect(model().attributeExists("uuid"))
            .andExpect(view().name("vaccination/list"))
    }

    @Test
    @Transactional
    @WithMockUser(username = "josdem", password = "12345678", roles = ["USER"])
    fun `should list only applied vaccinations`(testInfo: TestInfo) {
        log.info(testInfo.displayName)

        registerPet()

        val pet =
            petRepository
                .findByUuid(PET_UUID)
                .orElseThrow { RuntimeException("Pet not found") }

        vaccinationRepository.saveAll(
            listOf(
                Vaccination(
                    null,
                    "Rabies",
                    LocalDate.of(2026, 1, 15),
                    VaccinationStatus.APPLIED,
                    pet,
                ),
                Vaccination(
                    null,
                    "Distemper",
                    LocalDate.of(2026, 2, 15),
                    VaccinationStatus.PENDING,
                    pet,
                ),
            ),
        )

        val request =
            get("/vaccination/list")
                .param("uuid", PET_UUID)

        val result =
            mockMvc
                .perform(request)
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("vaccinations"))
                .andExpect(view().name("vaccination/list"))
                .andReturn()

        @Suppress("UNCHECKED_CAST")
        val vaccinations =
            result.modelAndView!!.model["vaccinations"] as List<Vaccination>

        assert(vaccinations.size == 1)
        assert(vaccinations.first().name == "Rabies")
        assert(vaccinations.first().status == VaccinationStatus.APPLIED)
    }

    private fun registerPet() {
        val request =
            multipart("/pet/save")
                .file(image)
                .with(csrf())
                .param("name", "Cremita")
                .param("uuid", PET_UUID)
                .param("birthDate", "2024-08-22")
                .param("sterilized", "true")
                .param("breed", "11")
                .param("user", "1")
                .param("weight", "6.50")
                .param("unit", WeightUnits.KG.name)
                .param("status", PetStatus.OWNED.toString())
                .param("type", PetType.DOG.toString())

        mockMvc
            .perform(request)
            .andExpect(status().isOk())
            .andExpect(view().name("pet/create"))
    }

    @Test
    @Transactional
    @WithMockUser(username = "josdem", password = "12345678", roles = ["USER"])
    fun `should update grooming vaccination with status pending`(testInfo: TestInfo) {
        log.info(testInfo.displayName)
        registerPet()

        val pet =
            petRepository
                .findByUuid(PET_UUID)
                .orElseThrow { RuntimeException("Pet not found") }

        vaccinationRepository.saveAll(
            listOf(
                Vaccination(
                    null,
                    "Grooming",
                    LocalDate.of(2026, 12, 22),
                    VaccinationStatus.APPLIED,
                    pet,
                ),
            ),
        )

        val request =
            get("/vaccination/update")
                .param("uuid", PET_UUID)

        mockMvc
            .perform(request)
            .andExpect(status().isOk())
            .andExpect(model().attributeExists("vaccinations"))
            .andExpect(view().name("vaccination/list"))
            .andReturn()
    }
}
