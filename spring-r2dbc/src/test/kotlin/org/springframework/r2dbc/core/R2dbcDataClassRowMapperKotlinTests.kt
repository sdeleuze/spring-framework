/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */

package org.springframework.r2dbc.core

import io.r2dbc.spi.ConnectionFactories
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.core.convert.ConversionService
import org.springframework.core.convert.support.DefaultConversionService

/**
 * Kotlin tests for R2DBC-based [DataClassRowMapper].
 */
class R2dbcDataClassRowMapperKotlinTests {

	private val client = DatabaseClient.create(ConnectionFactories.get("r2dbc:h2:mem:///value-class-tests"))


	@Test
	fun `Value class parameters with non-null columns`() {
		val sql = "select 'John' as name, 'Joe' as nick_name, 42 as age, cast(null as int) as height"
		assertThat(query(sql)).isEqualTo(Person(Name("John"), Name("Joe"), Age(42), null))
	}

	@Test
	fun `Value class parameters with null columns`() {
		val sql = "select 'John' as name, cast(null as varchar) as nick_name, 42 as age, cast(null as int) as height"
		assertThat(query(sql)).isEqualTo(Person(Name("John"), null, Age(42), null))
	}

	@Test
	fun `Nullable value class parameter with primitive underlying type and custom converter`() {
		val conversionService = DefaultConversionService()
		conversionService.addConverter(Int::class.javaObjectType, Age::class.java) { Age(it) }
		val sql = "select 'John' as name, 'Joe' as nick_name, 42 as age, 180 as height"
		assertThat(query(sql, conversionService)).isEqualTo(Person(Name("John"), Name("Joe"), Age(42), Age(180)))
	}

	private fun query(sql: String,
		conversionService: ConversionService = DefaultConversionService.getSharedInstance()): Person? {

		return client.sql(sql).map(DataClassRowMapper(Person::class.java, conversionService)).one().block()
	}


	@JvmInline
	value class Name(val value: String)

	@JvmInline
	value class Age(val value: Int)

	data class Person(val name: Name, val nickName: Name?, val age: Age, val height: Age?)

}
