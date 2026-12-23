/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */

package org.springframework.jdbc.core

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import org.springframework.core.convert.ConversionService
import org.springframework.core.convert.support.DefaultConversionService
import org.springframework.jdbc.datasource.SingleConnectionDataSource

/**
 * Tests for Kotlin value class support in [DataClassRowMapper] and [SimplePropertyRowMapper].
 */
class ValueClassRowMapperKotlinTests {

	private val dataSource = SingleConnectionDataSource("jdbc:h2:mem:", true)

	private val jdbcTemplate = JdbcTemplate(dataSource)


	@AfterEach
	fun close() = dataSource.destroy()

	@ParameterizedTest
	@EnumSource
	fun `Non-null columns`(type: MapperType) {
		val sql = "select 'John' as name, 'Joe' as nick_name, 42 as age, null as height"
		assertThat(query<Person>(type, sql)).isEqualTo(Person(Name("John"), Name("Joe"), Age(42), null))
	}

	@ParameterizedTest
	@EnumSource
	fun `Null columns`(type: MapperType) {
		val sql = "select 'John' as name, null as nick_name, 42 as age, null as height"
		assertThat(query<Person>(type, sql)).isEqualTo(Person(Name("John"), null, Age(42), null))
	}

	@ParameterizedTest
	@EnumSource
	fun `Nullable value class with primitive underlying type and custom converter`(type: MapperType) {
		val conversionService = DefaultConversionService()
		conversionService.addConverter(Int::class.javaObjectType, Age::class.java) { Age(it) }
		val sql = "select 'John' as name, null as nick_name, 42 as age, 180 as height"
		assertThat(query<Person>(type, sql, conversionService))
			.isEqualTo(Person(Name("John"), null, Age(42), Age(180)))
	}

	private inline fun <reified T : Any> query(type: MapperType, sql: String,
		conversionService: ConversionService = DefaultConversionService.getSharedInstance()): T? {

		val rowMapper: RowMapper<T> = when (type) {
			MapperType.DATA_CLASS -> DataClassRowMapper.newInstance(T::class.java, conversionService)
			MapperType.SIMPLE_PROPERTY -> SimplePropertyRowMapper(T::class.java, conversionService)
		}
		return jdbcTemplate.queryForObject(sql, rowMapper)
	}


	enum class MapperType { DATA_CLASS, SIMPLE_PROPERTY }

	@JvmInline
	value class Name(val value: String)

	@JvmInline
	value class Age(val value: Int)

	data class Person(val name: Name, val nickName: Name?, val age: Age, val height: Age?)

}
