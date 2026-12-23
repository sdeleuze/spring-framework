/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */

package org.springframework.validation

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.core.ResolvableType
import org.springframework.core.convert.ConversionService
import org.springframework.format.support.DefaultFormattingConversionService

/**
 * Kotlin tests for [DataBinder] with constructor binding.
 */
class DataBinderConstructKotlinTests {

	@Test
	fun `Value class parameters`() {
		val target = construct<Person>(mapOf("name" to "John", "nickname" to "Joe", "age" to "42"))
		assertThat(target).isEqualTo(Person(Name("John"), Name("Joe"), Age(42)))
	}

	@Test
	fun `Value class parameters without ConversionService`() {
		val target = construct<Person>(mapOf("name" to "John", "nickname" to "Joe", "age" to "42"), null)
		assertThat(target).isEqualTo(Person(Name("John"), Name("Joe"), Age(42)))
	}

	@Test
	fun `Missing nullable and optional value class parameters`() {
		val target = construct<Person>(mapOf("name" to "John"))
		assertThat(target).isEqualTo(Person(Name("John"), null, Age(18), null))
	}

	@Test
	fun `Conversion error on value class parameter`() {
		val binder = createBinder<Person>()
		binder.construct(MapValueResolver(mapOf("name" to "John", "age" to "a")))
		assertThat(binder.bindingResult.fieldErrors).singleElement().satisfies({
			assertThat(it.field).isEqualTo("age")
			assertThat(it.code).isEqualTo("typeMismatch")
		})
	}

	@Test
	fun `Nullable value class parameter with primitive underlying type requires a converter`() {
		val values = mapOf("name" to "John", "height" to "180")
		val binder = createBinder<Person>()
		binder.construct(MapValueResolver(values))
		assertThat(binder.bindingResult.fieldErrors).singleElement().satisfies({
			assertThat(it.field).isEqualTo("height")
			assertThat(it.code).isEqualTo("typeMismatch")
		})

		val conversionService = DefaultFormattingConversionService()
		conversionService.addConverter(String::class.java, Age::class.java) { Age(it.toInt()) }
		assertThat(construct<Person>(values, conversionService))
			.isEqualTo(Person(Name("John"), null, Age(18), Age(180)))
	}

	@Test
	fun `Value class collection elements with converter`() {
		val conversionService = DefaultFormattingConversionService()
		conversionService.addConverter(String::class.java, Name::class.java) { Name(it) }
		assertThat(construct<Tags>(mapOf("tags" to "a,b"), conversionService))
			.isEqualTo(Tags(listOf(Name("a"), Name("b"))))
	}

	@Test
	fun `Generic parameters next to a value class parameter`() {
		val target = construct<Team>(mapOf("name" to "A", "scores" to "1,2",
			"members[0].name" to "John", "members[1].name" to "Jane"))
		assertThat(target).isEqualTo(Team(Name("A"), listOf(1, 2),
			listOf(Person(Name("John"), null), Person(Name("Jane"), null))))
	}


	private inline fun <reified T> createBinder(
		conversionService: ConversionService? = DefaultFormattingConversionService()
	) = DataBinder(null).apply {
		setTargetType(ResolvableType.forClass(T::class.java))
		if (conversionService != null) {
			setConversionService(conversionService)
		}
	}

	private inline fun <reified T> construct(
		values: Map<String, Any>, conversionService: ConversionService? = DefaultFormattingConversionService()
	): T {
		val binder = createBinder<T>(conversionService)
		binder.construct(MapValueResolver(values))
		assertThat(binder.bindingResult.allErrors).isEmpty()
		return binder.target as T
	}


	@JvmInline
	value class Name(val value: String)

	@JvmInline
	value class Age(val value: Int)

	data class Person(val name: Name, val nickname: Name?, val age: Age = Age(18), val height: Age? = null)

	data class Team(val name: Name, val scores: List<Int>, val members: List<Person>)

	data class Tags(val tags: List<Name>)

	private class MapValueResolver(private val map: Map<String, Any>) : DataBinder.ValueResolver {

		override fun resolveValue(name: String, type: Class<*>) = map[name]

		override fun getNames() = map.keys
	}

}
